package net.minecraft.src;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public final class PacketRewindMode extends Packet {
    static final long LOGIN_MAGIC = 0x526577696e644d31L;
    static final String LOGIN_REPLY = "RewindModes1";

    static final int STATE = 0;
    static final int SWITCH = 1;
    static final int FLIGHT = 2;
    static final int GIVE = 3;
    static final int SPECTATE = 4;
    static final int CAMERA = 5;

    int action;
    int value;
    int detail;

    public PacketRewindMode() {
    }

    PacketRewindMode(int action, int value, int detail) {
        this.action = action;
        this.value = value;
        this.detail = detail;
    }

    @Override
    public void readPacketData(DataInputStream input) throws IOException {
        this.action = input.readUnsignedByte();
        this.value = input.readInt();
        this.detail = input.readInt();
    }

    @Override
    public void writePacketData(DataOutputStream output) throws IOException {
        output.writeByte(this.action);
        output.writeInt(this.value);
        output.writeInt(this.detail);
    }

    @Override
    public void processPacket(NetHandler handler) {
        handler.handleRewindMode(this);
    }

    @Override
    public int getPacketSize() {
        return 9;
    }
}
