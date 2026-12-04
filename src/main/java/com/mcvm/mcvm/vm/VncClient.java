package com.mcvm.mcvm.vm;

import com.mojang.blaze3d.platform.NativeImage;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;

/**
 * Lightweight pure-Java RFB 3.3 VNC client for VMware Workstation/Player RemoteDisplay.
 */
public final class VncClient implements AutoCloseable {
    private final Socket socket;
    private final DataInputStream in;
    private final DataOutputStream out;
    private final Object writeLock = new Object();
    private final Object readLock = new Object();
    private int width;
    private int height;
    private int[] pixels; // RGBA/ABGR packed for NativeImage
    private boolean firstRequest = true;

    public VncClient(String host, int port, String password, int timeoutMs) throws IOException {
        this.socket = new Socket();
        this.socket.connect(new InetSocketAddress(host, port), timeoutMs);
        this.socket.setSoTimeout(1500);
        this.socket.setTcpNoDelay(true);
        this.in = new DataInputStream(new BufferedInputStream(socket.getInputStream(), 65536));
        this.out = new DataOutputStream(socket.getOutputStream());

        // 1. ProtocolVersion handshake
        byte[] serverVer = new byte[12];
        in.readFully(serverVer);
        out.write("RFB 003.003\n".getBytes(StandardCharsets.US_ASCII));
        out.flush();

        // 2. Security (RFB 3.3: uint32 securityType)
        int secType = in.readInt();
        if (secType == 0) {
            int reasonLen = in.readInt();
            byte[] reasonBytes = new byte[Math.min(reasonLen, 1024)];
            in.readFully(reasonBytes);
            throw new IOException("VNC connection failed: " + new String(reasonBytes, StandardCharsets.UTF_8));
        } else if (secType == 2) {
            // VNC Authentication (DES challenge-response)
            byte[] challenge = new byte[16];
            in.readFully(challenge);
            byte[] response = encryptVncChallenge(challenge, password != null ? password : "");
            out.write(response);
            out.flush();
            int authResult = in.readInt();
            if (authResult != 0) {
                throw new IOException("VNC authentication failed (code " + authResult + ")");
            }
        } else if (secType != 1) {
            throw new IOException("Unsupported VNC security type: " + secType);
        }

        // 3. ClientInit (shared = 1)
        out.writeByte(1);
        out.flush();

        // 4. ServerInit
        this.width = in.readUnsignedShort();
        this.height = in.readUnsignedShort();
        in.skipBytes(16); // server pixel format
        int nameLen = in.readInt();
        if (nameLen > 0 && nameLen < 4096) {
            in.skipBytes(nameLen);
        }
        this.pixels = new int[this.width * this.height];

        // 5. SetPixelFormat: 32bpp, 24-bit depth, little-endian, true-color BGRX
        out.writeByte(0); // SetPixelFormat
        out.writeByte(0);
        out.writeByte(0);
        out.writeByte(0);
        out.writeByte(32); // bpp
        out.writeByte(24); // depth
        out.writeByte(0);  // big-endian = 0 (little-endian)
        out.writeByte(1);  // true-color = 1
        out.writeShort(255); // redMax
        out.writeShort(255); // greenMax
        out.writeShort(255); // blueMax
        out.writeByte(16); // redShift
        out.writeByte(8);  // greenShift
        out.writeByte(0);  // blueShift
        out.writeByte(0);
        out.writeByte(0);
        out.writeByte(0);

        // 6. SetEncodings: Raw (0) + DesktopSize (-223)
        out.writeByte(2); // SetEncodings
        out.writeByte(0);
        out.writeShort(2);
        out.writeInt(0);    // Raw
        out.writeInt(-223); // DesktopSize pseudo-encoding
        out.flush();
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public NativeImage requestAndReadFrame() throws IOException {
        synchronized (readLock) {
            synchronized (writeLock) {
                out.writeByte(3); // FramebufferUpdateRequest
                out.writeByte(firstRequest ? 0 : 1);
                firstRequest = false;
                out.writeShort(0);
                out.writeShort(0);
                out.writeShort(width);
                out.writeShort(height);
                out.flush();
            }

            while (true) {
                int msgType;
                try {
                    msgType = in.readUnsignedByte();
                } catch (SocketTimeoutException e) {
                    return null;
                }
                switch (msgType) {
                case 0 -> {
                    in.readUnsignedByte(); // padding
                    int numRects = in.readUnsignedShort();
                    for (int r = 0; r < numRects; r++) {
                        int rx = in.readUnsignedShort();
                        int ry = in.readUnsignedShort();
                        int rw = in.readUnsignedShort();
                        int rh = in.readUnsignedShort();
                        int encoding = in.readInt();
                        if (encoding == -223) {
                            this.width = Math.max(1, rw);
                            this.height = Math.max(1, rh);
                            this.pixels = new int[this.width * this.height];
                            this.firstRequest = true;
                            continue;
                        }
                        if (encoding != 0) {
                            throw new IOException("Unexpected VNC encoding: " + encoding);
                        }
                        byte[] rowBuf = new byte[rw * 4];
                        for (int y = 0; y < rh; y++) {
                            in.readFully(rowBuf);
                            int destY = ry + y;
                            if (destY >= 0 && destY < height) {
                                int rowOffset = destY * width;
                                for (int x = 0; x < rw; x++) {
                                    int destX = rx + x;
                                    if (destX >= 0 && destX < width) {
                                        int b = rowBuf[x * 4] & 0xFF;
                                        int g = rowBuf[x * 4 + 1] & 0xFF;
                                        int red = rowBuf[x * 4 + 2] & 0xFF;
                                        // NativeImage.setPixelRGBA takes ABGR
                                        pixels[rowOffset + destX] = (0xFF << 24) | (b << 16) | (g << 8) | red;
                                    }
                                }
                            }
                        }
                    }
                    NativeImage img = new NativeImage(NativeImage.Format.RGBA, width, height, false);
                    for (int y = 0; y < height; y++) {
                        int rowOffset = y * width;
                        for (int x = 0; x < width; x++) {
                            img.setPixelRGBA(x, y, pixels[rowOffset + x]);
                        }
                    }
                    return img;
                }
                case 1 -> {
                    in.readUnsignedByte();
                    in.readUnsignedShort();
                    int numColors = in.readUnsignedShort();
                    in.skipBytes(numColors * 6);
                }
                case 2 -> {
                    // Bell
                }
                case 3 -> {
                    in.skipBytes(3);
                    int len = in.readInt();
                    if (len > 0) {
                        in.skipBytes(len);
                    }
                }
                default -> throw new IOException("Unknown VNC server message: " + msgType);
                }
            }
        }
    }

    public void sendKey(int keysym, boolean pressed) throws IOException {
        if (keysym == 0) {
            return;
        }
        synchronized (writeLock) {
            out.writeByte(4);
            out.writeByte(pressed ? 1 : 0);
            out.writeShort(0);
            out.writeInt(keysym);
            out.flush();
        }
    }

    public void sendPointer(int absX, int absY, int buttonMask) throws IOException {
        int px = Math.max(0, Math.min(width - 1, (absX * width) / 32768));
        int py = Math.max(0, Math.min(height - 1, (absY * height) / 32768));
        synchronized (writeLock) {
            out.writeByte(5);
            out.writeByte(buttonMask & 0xFF);
            out.writeShort(px);
            out.writeShort(py);
            out.flush();
        }
    }

    public boolean isConnected() {
        return !socket.isClosed() && socket.isConnected();
    }

    private static byte[] encryptVncChallenge(byte[] challenge, String password) throws IOException {
        try {
            byte[] key = new byte[8];
            byte[] pwBytes = password.getBytes(StandardCharsets.US_ASCII);
            for (int i = 0; i < 8; i++) {
                byte b = i < pwBytes.length ? pwBytes[i] : 0;
                // RFB spec reverses bit order in each DES key byte
                key[i] = (byte) (Integer.reverse(b & 0xFF) >>> 24);
            }
            Cipher cipher = Cipher.getInstance("DES/ECB/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(key, "DES"));
            return cipher.doFinal(challenge);
        } catch (Exception e) {
            throw new IOException("VNC DES auth error: " + e.getMessage(), e);
        }
    }

    @Override
    public void close() {
        try {
            socket.close();
        } catch (IOException ignored) {
        }
    }
}
