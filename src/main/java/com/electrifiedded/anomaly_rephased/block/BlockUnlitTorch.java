package com.electrifiedded.anomaly_rephased.block;

import com.electrifiedded.anomaly_rephased.A;
import com.electrifiedded.anomaly_rephased.AnomalyMod;
import com.electrifiedded.anomaly_rephased.entity.EntityALook;
import com.electrifiedded.anomaly_rephased.entity.EntityADarkness;
import net.minecraft.block.Block;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import java.util.Random;

/**
 * UnlitTorchBlock + UnlitTorchWallBlock: a torch the anomalies put out. LIT = the original's blockstate property (1 = torch.png, light 9;
 * 0 = unlit_torch.png). While an anomaly's "torch" tag says so it blinks / goes dark; otherwise it turns back into a vanilla torch.
 */
public class BlockUnlitTorch extends BlockTorch {
    public static final PropertyBool LIT = PropertyBool.create("lit");

    public BlockUnlitTorch() {
        setRegistryName(AnomalyMod.MODID, "unlit_torch");
        setTranslationKey(AnomalyMod.MODID + ".unlit_torch");
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.UP).withProperty(LIT, false));
        setHardness(0); setSoundType(net.minecraft.block.SoundType.WOOD);
        setTickRandomly(false);
    }

    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, FACING, LIT); }

    @Override
    public IBlockState getStateFromMeta(int meta) { return super.getStateFromMeta(meta & 7).withProperty(LIT, (meta & 8) != 0); }

    @Override
    public int getMetaFromState(IBlockState s) { return super.getMetaFromState(s) | (s.getValue(LIT) ? 8 : 0); }

    @Override public int getLightValue(IBlockState s, IBlockAccess w, BlockPos p) { return s.getValue(LIT) ? 9 : 0; }
    @Override public int tickRate(World w) { return 1; }
    @Override public Item getItemDropped(IBlockState s, Random r, int f) { return Item.getItemFromBlock(Blocks.TORCH); }
    @Override public ItemStack getItem(World w, BlockPos p, IBlockState s) { return new ItemStack(Blocks.TORCH); }

    @Override
    public void randomDisplayTick(IBlockState s, World w, BlockPos p, Random r) {
        if (s.getValue(LIT)) super.randomDisplayTick(s, w, p, r);
    }

    @Override
    public void onBlockAdded(World w, BlockPos p, IBlockState s) {
        super.onBlockAdded(w, p, s);
        if (!w.isRemote) w.scheduleUpdate(p, this, 1);
    }

    /** back to the vanilla torch with the same facing */
    static void restore(World w, BlockPos p, IBlockState s) {
        w.setBlockState(p, Blocks.TORCH.getDefaultState().withProperty(BlockTorch.FACING, s.getValue(FACING)), 3);
    }

    /** UnlitTorchOnTickUpdate */
    @Override
    public void updateTick(World w, BlockPos pos, IBlockState s, Random rnd) {
        if (w.isRemote) return;
        String mode = null;
        for (Entity e : w.getEntitiesWithinAABB(Entity.class, new AxisAlignedBB(pos).grow(22.5))) {
            if (!(e instanceof com.electrifiedded.anomaly_rephased.entity.EntityAnomaly)) continue;
            mode = e.getEntityData().getString("torch");
            if (!mode.isEmpty()) break;
        }
        if ("blink".equals(mode)) {
            w.setBlockState(pos, s.withProperty(LIT, !s.getValue(LIT)), 3);
        } else if ("off".equals(mode)) {
            if (s.getValue(LIT)) w.setBlockState(pos, s.withProperty(LIT, false), 3);
        } else if ("on".equals(mode)) {
            restore(w, pos, s);
            return;
        }
        boolean look = !w.getEntitiesWithinAABB(EntityALook.class, new AxisAlignedBB(pos).grow(45)).isEmpty()
                || !w.getEntitiesWithinAABB(EntityADarkness.class, new AxisAlignedBB(pos).grow(45)).isEmpty();
        if (!A.hasSpawned(w) || !look) {
            restore(w, pos, s);
            return;
        }
        w.scheduleUpdate(pos, this, 1);
    }

    /** vanilla torch / redstone lamp / redstone torch -> put out; true if something changed */
    public static boolean extinguish(World w, BlockPos p, net.minecraft.block.Block unlit, float vol) {
        IBlockState s = w.getBlockState(p);
        Block b = s.getBlock();
        if (b == Blocks.TORCH) {
            w.setBlockState(p, unlit.getDefaultState().withProperty(FACING, s.getValue(BlockTorch.FACING)).withProperty(LIT, false), 3);
        } else if (b == Blocks.REDSTONE_TORCH) {
            w.setBlockState(p, Blocks.UNLIT_REDSTONE_TORCH.getDefaultState().withProperty(BlockTorch.FACING, s.getValue(BlockTorch.FACING)), 3);
        } else if (b == Blocks.LIT_REDSTONE_LAMP) {
            w.setBlockState(p, Blocks.REDSTONE_LAMP.getDefaultState(), 3);
        } else return false;
        if (vol > 0) w.playSound(null, p, net.minecraft.init.SoundEvents.BLOCK_FIRE_EXTINGUISH, SoundCategory.NEUTRAL, vol, 1f);
        return true;
    }
}
