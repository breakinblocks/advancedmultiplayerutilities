package com.breakinblocks.amu.util;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.UUID;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;

public final class NbtFiles {
    private NbtFiles() {}

    public static NBTTagCompound uuidTag(UUID id) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("M", id.getMostSignificantBits());
        tag.setLong("L", id.getLeastSignificantBits());
        return tag;
    }

    @Nullable
    public static UUID readUuid(NBTTagCompound tag) {
        if (!tag.hasKey("M") || !tag.hasKey("L")) {
            return null;
        }
        return new UUID(tag.getLong("M"), tag.getLong("L"));
    }

    public static Path backup(Path file) {
        return file.resolveSibling(file.getFileName() + "_old");
    }

    public static NBTTagCompound read(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            return CompressedStreamTools.readCompressed(in);
        }
    }

    public static void write(NBTTagCompound tag, Path file) throws IOException {
        try (OutputStream out = Files.newOutputStream(file)) {
            CompressedStreamTools.writeCompressed(tag, out);
        }
    }

    public static void load(Path file, Consumer<NBTTagCompound> reader) throws IOException {
        Path backup = backup(file);
        if (Files.notExists(file) && Files.notExists(backup)) {
            return;
        }
        try {
            reader.accept(read(file));
            return;
        } catch (IOException | RuntimeException primaryFailure) {
            try {
                reader.accept(read(backup));
                Path recovery = Files.createTempFile(
                        file.getParent(), file.getFileName().toString(), ".recovery");
                try {
                    Files.copy(backup, recovery, StandardCopyOption.REPLACE_EXISTING);
                    replace(recovery, file);
                } finally {
                    Files.deleteIfExists(recovery);
                }
            } catch (IOException | RuntimeException backupFailure) {
                IOException failure = new IOException("No recoverable NBT record at " + file, primaryFailure);
                failure.addSuppressed(backupFailure);
                throw failure;
            }
        }
    }

    public static void save(Path file, NBTTagCompound tag) throws IOException {
        Files.createDirectories(file.getParent());
        Path pending = Files.createTempFile(file.getParent(), file.getFileName().toString(), ".pending");
        try {
            write(tag, pending);
            try (FileChannel channel = FileChannel.open(pending, StandardOpenOption.WRITE)) {
                channel.force(true);
            }
            if (Files.exists(file)) {
                Path retained = Files.createTempFile(
                        file.getParent(), file.getFileName().toString(), ".backup");
                try {
                    Files.copy(file, retained, StandardCopyOption.REPLACE_EXISTING);
                    replace(retained, backup(file));
                } finally {
                    Files.deleteIfExists(retained);
                }
            }
            replace(pending, file);
        } finally {
            Files.deleteIfExists(pending);
        }
    }

    private static void replace(Path source, Path target) throws IOException {
        Files.move(source, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }
}
