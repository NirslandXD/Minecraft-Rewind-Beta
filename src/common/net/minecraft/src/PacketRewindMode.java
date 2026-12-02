package net.minecraft.src;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

public final class PacketRewindMode extends Packet {
   static final long LOGIN_MAGIC = 5937282978465205553L;
   static final String LOGIN_REPLY = "RewindModes1";
   static final int STATE = 0;
   static final int SWITCH = 1;
   static final int FLIGHT = 2;
   static final int GIVE = 3;
   static final int SPECTATE = 4;
   static final int CAMERA = 5;
   static final int CURSOR = 6;
   static final int POISON = 7;
   static final int EXACT_SLOT_CAPABILITY = 4;
   static final int CREATIVE_CURSOR_CAPABILITY = 8;
   static final int INVENTORY_GESTURES_CAPABILITY = 16;
   static final int PHOTO_MODE_DISABLED = 32;
   static final int PRECISE_PLACEMENT_CAPABILITY = 64;
   static final int EXACT_SLOT = 4096;
   static final int EXACT_SLOT_MASK = 6143;
   int action;
   int value;
   int detail;

   public PacketRewindMode() {
   }

   PacketRewindMode(int i1, int i2, int i3) {
      this.action = i1;
      this.value = i2;
      this.detail = i3;
   }

   @Override
   public void readPacketData(DataInputStream var1) throws IOException {
      this.action = var1.readUnsignedByte();
      this.value = var1.readInt();
      this.detail = var1.readInt();
   }

   @Override
   public void writePacketData(DataOutputStream var1) throws IOException {
      var1.writeByte(this.action);
      var1.writeInt(this.value);
      var1.writeInt(this.detail);
   }

   @Override
   public void processPacket(NetHandler var1) {
      var1.handleRewindMode(this);
   }

   @Override
   public int getPacketSize() {
      return 9;
   }
}
