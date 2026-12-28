package net.minecraft.server;

import com.legacyminecraft.poseidon.Poseidon;
import com.legacyminecraft.poseidon.profile.MinecraftProfile;
import org.jspecify.annotations.Nullable;

import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.FilenameFilter;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;
import java.util.logging.Logger;

public class PlayerNBTManager implements PlayerFileData, IDataManager {

    private static final Logger a = Logger.getLogger("Minecraft");
    private final File b;
    private final File c;
    private final File d;
    private final long e = System.currentTimeMillis();
    private @Nullable UUID uuid = null; // CraftBukkit

    public PlayerNBTManager(File file1, String s, boolean flag) {
        this.b = new File(file1, s);
        this.b.mkdirs();
        this.c = new File(this.b, "players");
        this.d = new File(this.b, "data");
        this.d.mkdirs();
        if (flag) {
            this.c.mkdirs();
        }

        this.f();
    }

    private void f() {
        try {
            File file1 = new File(this.b, "session.lock");
            DataOutputStream dataoutputstream = new DataOutputStream(new FileOutputStream(file1));

            try {
                dataoutputstream.writeLong(this.e);
            } finally {
                dataoutputstream.close();
            }
        } catch (IOException ioexception) {
            ioexception.printStackTrace();
            throw new RuntimeException("Failed to check session lock, aborting");
        }
    }

    public File a() { // Poseidon - protected -> public
        return this.b;
    }

    public void b() {
        try {
            File file1 = new File(this.b, "session.lock");
            DataInputStream datainputstream = new DataInputStream(new FileInputStream(file1));

            try {
                if (datainputstream.readLong() != this.e) {
                    throw new MinecraftException("The save is being accessed from another location, aborting");
                }
            } finally {
                datainputstream.close();
            }
        } catch (IOException ioexception) {
            throw new MinecraftException("Failed to check session lock, aborting");
        }
    }

    public IChunkLoader a(WorldProvider worldprovider) {
        if (worldprovider instanceof WorldProviderHell) {
            File file1 = new File(this.b, "DIM-1");

            file1.mkdirs();
            return new ChunkLoader(file1, true);
        } else {
            return new ChunkLoader(this.b, true);
        }
    }

    public @Nullable WorldData c() {
        File file1 = new File(this.b, "level.dat");
        NBTTagCompound nbttagcompound;
        NBTTagCompound nbttagcompound1;

        if (file1.exists()) {
            try {
                nbttagcompound = CompressedStreamTools.a(new FileInputStream(file1));
                nbttagcompound1 = nbttagcompound.k("Data");
                return new WorldData(nbttagcompound1);
            } catch (Exception exception) {
                exception.printStackTrace();
            }
        }

        file1 = new File(this.b, "level.dat_old");
        if (file1.exists()) {
            try {
                nbttagcompound = CompressedStreamTools.a(new FileInputStream(file1));
                nbttagcompound1 = nbttagcompound.k("Data");
                return new WorldData(nbttagcompound1);
            } catch (Exception exception1) {
                exception1.printStackTrace();
            }
        }

        return null;
    }

    public void a(WorldData worlddata, List<EntityHuman> list) {
        NBTTagCompound nbttagcompound = worlddata.a(list);
        NBTTagCompound nbttagcompound1 = new NBTTagCompound();

        nbttagcompound1.a("Data", (NBTBase) nbttagcompound);

        try {
            File file1 = new File(this.b, "level.dat_new");
            File file2 = new File(this.b, "level.dat_old");
            File file3 = new File(this.b, "level.dat");

            CompressedStreamTools.a(nbttagcompound1, (OutputStream) (new FileOutputStream(file1)));
            if (file2.exists()) {
                file2.delete();
            }

            file3.renameTo(file2);
            if (file3.exists()) {
                file3.delete();
            }

            file1.renameTo(file3);
            if (file1.exists()) {
                file1.delete();
            }
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    public void a(WorldData worlddata) {
        NBTTagCompound nbttagcompound = worlddata.a();
        NBTTagCompound nbttagcompound1 = new NBTTagCompound();

        nbttagcompound1.a("Data", (NBTBase) nbttagcompound);

        try {
            File file1 = new File(this.b, "level.dat_new");
            File file2 = new File(this.b, "level.dat_old");
            File file3 = new File(this.b, "level.dat");

            CompressedStreamTools.a(nbttagcompound1, (OutputStream) (new FileOutputStream(file1)));
            if (file2.exists()) {
                file2.delete();
            }

            file3.renameTo(file2);
            if (file3.exists()) {
                file3.delete();
            }

            file1.renameTo(file3);
            if (file1.exists()) {
                file1.delete();
            }
        } catch (Exception exception) {
            exception.printStackTrace();
        }
    }

    public void a(EntityHuman entityhuman) {
        NBTTagCompound nbttagcompound = new NBTTagCompound();
        entityhuman.d(nbttagcompound);
        // Poseidon start
        saveData(entityhuman.name, entityhuman.getUniqueId(), nbttagcompound);
    }

    public void saveData(String name, UUID uniqueId, NBTTagCompound nbttagcompound) {
        try {
            File file1 = new File(this.c, "_tmp_.dat");
            File file2;
            if (Poseidon.getConfig().uuidSupport.storePlayerDataByUuid) {
                file2 = new File(this.c, uniqueId + ".dat");
            } else {
                file2 = new File(this.c, name + ".dat");
            }

            CompressedStreamTools.a(nbttagcompound, (OutputStream) (new FileOutputStream(file1)));
            if (file2.exists()) {
                file2.delete();
            }

            file1.renameTo(file2);
        } catch (Exception exception) {
            a.warning("Failed to save player data for " + name);
        }
    }
    // Poseidon end

    public void b(EntityHuman entityhuman) {
        // Poseidon start
        NBTTagCompound nbttagcompound;
        if (entityhuman instanceof EntityPlayer entityplayer) {
            nbttagcompound = this.a(entityplayer.profile);
        } else {
            nbttagcompound = this.a(MinecraftProfile.createOffline(entityhuman.name));
        }
        // Poseidon end

        if (nbttagcompound != null) {
            entityhuman.e(nbttagcompound);
        }
    }

    public @Nullable NBTTagCompound a(String s) {
        try {
            File file1 = new File(this.c, s + ".dat");

            if (file1.exists()) {
                return CompressedStreamTools.a(new FileInputStream(file1));
            }
        } catch (Exception exception) {
            a.warning("Failed to load player data for " + s);
        }

        return null;
    }

    // Poseidon start
    public @Nullable NBTTagCompound a(MinecraftProfile profile) {
        try {
            File file = getPlayerDataFile(profile);
            if (file.exists()) {
                return CompressedStreamTools.a(new FileInputStream(file));
            }
        } catch (Exception exception) {
            a.warning("Failed to load player data for " + profile.name());
        }

        return null;
    }

    public File getPlayerDataFile(MinecraftProfile profile) throws IOException {
        if (Poseidon.getConfig().uuidSupport.storePlayerDataByUuid) {
            return getUuidDatFile(profile);
        } else {
            return getNameDatFile(profile.name());
        }
    }

    private File getFileByNameIgnoreCase(String name) {
        FilenameFilter filter = (_, fileName) -> fileName.equalsIgnoreCase(name);
        File[] matches = this.c.listFiles(filter);
        return matches.length == 0 ? new File(this.c, name) : matches[0];
    }

    private File getUuidDatFile(MinecraftProfile profile) throws IOException {
        String fileName = profile.id() + ".dat";
        File file = new File(this.c, fileName);
        if (!file.exists()) {
            File nameFile = getFileByNameIgnoreCase(profile.name() + ".dat");
            if (nameFile.exists()) {
                a.info("Moving player data of " + profile.name() + " to " + fileName);
                Files.copy(nameFile.toPath(), file.toPath());
                Files.move(nameFile.toPath(), new File(this.c, profile.name() + ".dat.backup").toPath());
            }
        }

        return file;
    }

    private File getNameDatFile(String name) throws IOException {
        String fileName = name + ".dat";
        File file = getFileByNameIgnoreCase(fileName);
        if (!file.getName().equals(fileName)) {
            File correctFile = new File(this.c, fileName);
            Files.move(file.toPath(), correctFile.toPath());
            file = correctFile;
        }

        return file;
    }
    // Poseidon end

    public PlayerFileData d() {
        return this;
    }

    public void e() {}

    public File b(String s) {
        return new File(this.d, s + ".dat");
    }

    // CraftBukkit start
    public UUID getUUID() {
        if (this.uuid != null) return this.uuid;
        try {
            File file1 = new File(this.b, "uid.dat");
            if (!file1.exists()) {
                DataOutputStream dos = new DataOutputStream(new FileOutputStream(file1));
                this.uuid = UUID.randomUUID();
                dos.writeLong(this.uuid.getMostSignificantBits());
                dos.writeLong(this.uuid.getLeastSignificantBits());
                dos.close();
            }
            else {
                DataInputStream dis = new DataInputStream(new FileInputStream(file1));
                this.uuid = new UUID(dis.readLong(), dis.readLong());
                dis.close();
            }
            return this.uuid;
        }
        catch (IOException ex) {
            return null;
        }
    }
    // CraftBukkit end
}
