package net.minecraft.src;

public enum RewindGameMode {
   SURVIVAL(0, "Survival"),
   CREATIVE(1, "Creative"),
   SPECTATOR(3, "Spectator");

   public final int id;
   public final String label;

   private RewindGameMode(int i3, String string4) {
      this.id = i3;
      this.label = string4;
   }

   public static RewindGameMode byId(int i0) {
      for (RewindGameMode var4 : values()) {
         if (var4.id == i0) {
            return var4;
         }
      }

      return null;
   }

   public static RewindGameMode fromPlayerData(NBTTagCompound nBTTagCompound0) {
      RewindGameMode var1 = nBTTagCompound0 == null ? null : byId(nBTTagCompound0.getInteger("RewindGameMode"));
      return var1 == null ? SURVIVAL : var1;
   }

   public static RewindGameMode parse(String string0) {
      for (RewindGameMode var4 : values()) {
         if (var4.name().equalsIgnoreCase(string0) || Integer.toString(var4.id).equals(string0)) {
            return var4;
         }
      }

      return null;
   }

   public static boolean isSpectator(Object object0) {
      return object0 instanceof EntityPlayer && ((EntityPlayer)object0).rewindMode() == SPECTATOR;
   }
}
