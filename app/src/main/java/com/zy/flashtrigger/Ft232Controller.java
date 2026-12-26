package com.zy.flashtrigger;

import android.content.Context;
import android.content.Intent;
import android.app.PendingIntent;
import android.hardware.usb.UsbDevice;
import android.hardware.usb.UsbDeviceConnection;
import android.hardware.usb.UsbManager;

import com.hoho.android.usbserial.driver.FtdiSerialDriver;
import com.hoho.android.usbserial.driver.UsbSerialDriver;
import com.hoho.android.usbserial.driver.UsbSerialPort;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * FT232R 底层控制：枚举设备、申请权限、打开串口、控制 DTR 物理电平。
 * 单例持有，进程内长驻，退后台不主动断开，供悬浮按钮与时序编排复用。
 *
 * 电平极性（重要）：
 * FT232 的 DTR# 引脚是低有效。库内 setDTR(true) 实际把 DTR# 拉低，
 * setDTR(false) 把 DTR# 拉高。本类用 setPhysicalHigh(high) 做一层反相封装：
 *   要物理高 -> setDTR(false)；要物理低 -> setDTR(true)。
 * 若实测方向与预期相反，把 invert 置 true 即可整体取反。
 */
public class Ft232Controller {

    public static final int FTDI_VID = 0x0403;
    public static final int FTDI_PID = 0x6001;

    private static Ft232Controller instance;

    private final Context appContext;
    private final UsbManager usbManager;
    private UsbDevice device;
    private UsbDeviceConnection connection;
    private UsbSerialPort port;
    private boolean invert = false;

    // TXD 跟随闪灯：后台线程循环写字节，驱动小板 TX 指示灯闪烁；松开触发即停。
    private Thread txThread;
    private volatile boolean txBlinking = false;

    private Ft232Controller(Context context) {
        appContext = context.getApplicationContext();
        usbManager = (UsbManager) appContext.getSystemService(Context.USB_SERVICE);
    }

    public static synchronized Ft232Controller getInstance(Context context) {
        if (instance == null) instance = new Ft232Controller(context);
        return instance;
    }

    /** 列出当前接入的 FTDI FT232R 设备（0403:6001）。 */
    public List<UsbDevice> listFtdiDevices() {
        List<UsbDevice> out = new ArrayList<>();
        for (UsbDevice d : usbManager.getDeviceList().values()) {
            if (d.getVendorId() == FTDI_VID && d.getProductId() == FTDI_PID) {
                out.add(d);
            }
        }
        return out;
    }

    public boolean hasPermission(UsbDevice d) {
        return usbManager.hasPermission(d);
    }

    public void requestPermission(UsbDevice d, PendingIntent pi) {
        usbManager.requestPermission(d, pi);
    }

    /** 打开设备并进入待机（物理低电平）。 */
    public void open(UsbDevice d) throws IOException {
        close();
        connection = usbManager.openDevice(d);
        if (connection == null) {
            throw new IOException(appContext.getString(R.string.err_open_usb));
        }
        UsbSerialDriver driver = new FtdiSerialDriver(d);
        List<UsbSerialPort> ports = driver.getPorts();
        if (ports.isEmpty()) {
            throw new IOException(appContext.getString(R.string.err_no_port));
        }
        port = ports.get(0);
        port.open(connection);
        port.setParameters(9600, 8, UsbSerialPort.STOPBITS_1, UsbSerialPort.PARITY_NONE);
        this.device = d;
        // 待机默认物理低电平，TX 指示灯熄灭
        stopTxBlink();
        setPhysicalHigh(false);
    }

    public boolean isOpen() {
        return port != null && port.isOpen();
    }

    public void setInvert(boolean value) {
        this.invert = value;
    }

    /**
     * 控制 DTR 输出物理电平。
     * @param high true=物理高电平，false=物理低电平
     */
    public void setPhysicalHigh(boolean high) throws IOException {
        if (port == null) return;
        // 默认映射：物理高 -> setDTR(false)，物理低 -> setDTR(true)；invert 时取反
        boolean dtrEnable = invert ? high : !high;
        port.setDTR(dtrEnable);
    }

    /** 启动 TXD 闪灯：后台线程循环发一个 0x55（电平跳变多），驱动小板 TX 灯闪烁。 */
    public void startTxBlink() {
        if (txBlinking || port == null || !port.isOpen()) return;
        txBlinking = true;
        txThread = new Thread(() -> {
            byte[] one = {(byte) 0x55};
            while (txBlinking) {
                try {
                    if (port == null || !port.isOpen()) break;
                    port.write(one, 200);
                    Thread.sleep(8);
                } catch (InterruptedException e) {
                    break;
                } catch (IOException e) {
                    break;
                }
            }
        }, "tx-blink");
        txThread.start();
    }

    /** 停止 TXD 闪灯：停掉后台线程，TX 灯熄灭。 */
    public void stopTxBlink() {
        txBlinking = false;
        if (txThread != null) {
            txThread.interrupt();
            txThread = null;
        }
    }

    public void close() {
        stopTxBlink();
        if (port != null) {
            try { port.close(); } catch (Exception ignored) {}
            port = null;
        }
        if (connection != null) {
            connection.close();
            connection = null;
        }
        device = null;
    }
}
