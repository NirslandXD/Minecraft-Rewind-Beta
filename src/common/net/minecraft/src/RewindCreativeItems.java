package net.minecraft.src;

final class RewindCreativeItems {
   private RewindCreativeItems() {
   }

   static int variantCount(int i0) {
      if (i0 > 0 && i0 < Item.itemsList.length && Item.itemsList[i0] != null) {
         switch (i0) {
            case 6:
            case 17:
            case 18:
               return 3;
            case 8:
            case 9:
            case 10:
            case 11:
            case 26:
            case 34:
            case 36:
            case 43:
            case 51:
            case 55:
            case 59:
            case 62:
            case 63:
            case 64:
            case 68:
            case 71:
            case 74:
            case 75:
            case 83:
            case 90:
            case 92:
            case 93:
            case 94:
               return 0;
            case 35:
            case 351:
               return 16;
            case 44:
               return 4;
            case 263:
               return 2;
            default:
               return 1;
         }
      } else {
         return 0;
      }
   }

   static ItemStack create(int i0, int i1, boolean z2) {
      return i1 >= 0 && i1 < variantCount(i0) ? new ItemStack(i0, z2 ? 1 : Item.itemsList[i0].getItemStackLimit(), i1) : null;
   }

   static boolean give(EntityPlayer entityPlayer0, int i1, int i2, int i3, boolean z4) {
      ItemStack var5 = create(i1, i2, z4);
      return var5 != null && setSlot(entityPlayer0, i1, i2, i3, var5.stackSize);
   }

   static boolean setSlot(EntityPlayer entityPlayer0, int i1, int i2, int i3, int i4) {
      if (entityPlayer0.rewindMode() != RewindGameMode.CREATIVE || i3 < 0 || i3 >= 9) {
         return false;
      } else if (i1 == 0 && i2 == 0 && i4 == 0) {
         entityPlayer0.inventory.setInventorySlotContents(i3, null);
         return true;
      } else {
         ItemStack var5 = createStack(i1, i2, i4);
         if (var5 == null) {
            return false;
         } else {
            entityPlayer0.inventory.setInventorySlotContents(i3, var5);
            return true;
         }
      }
   }

   static ItemStack createStack(int i0, int i1, int i2) {
      ItemStack var3 = create(i0, i1, false);
      if (var3 != null && i2 >= 1 && i2 <= var3.stackSize) {
         var3.stackSize = i2;
         return var3;
      } else {
         return null;
      }
   }

   static boolean setCursor(EntityPlayer entityPlayer0, int i1, int i2, int i3) {
      if (entityPlayer0.rewindMode() != RewindGameMode.CREATIVE) {
         return false;
      } else if (i1 == 0 && i2 == 0 && i3 == 0) {
         entityPlayer0.inventory.setItemStack(null);
         return true;
      } else {
         ItemStack var4 = createStack(i1, i2, i3);
         if (var4 == null) {
            return false;
         } else {
            entityPlayer0.inventory.setItemStack(var4);
            return true;
         }
      }
   }
}
