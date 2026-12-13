package com.breakinblocks.amu.util;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;

public final class NbtFiles {
    private NbtFiles() {}

    public static Path backup(Path file) {
        return file.resolveSibling(file.getFileName() + "_old");
    }

    public static void load(Path file, Consumer<CompoundTag> reader) throws IOException {
        Path backup = backup(file);
        if (Files.notExists(file) && Files.notExists(backup)) {
            return;
        }
        try {
            reader.accept(NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap()));
            return;
        } catch (IOException | RuntimeException primaryFailure) {
            try {
                reader.accept(NbtIo.readCompressed(backup, NbtAccounter.unlimitedHeap()));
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

    public static void save(Path file, CompoundTag tag) throws IOException {
        Files.createDirectories(file.getParent());
        Path pending = Files.createTempFile(file.getParent(), file.getFileName().toString(), ".pending");
        try {
            NbtIo.writeCompressed(tag, pending);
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
