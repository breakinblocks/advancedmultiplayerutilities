package com.breakinblocks.amu.net;

import com.breakinblocks.amu.client.TabNameHandler;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

public final class UpdateTabNameHandler implements IMessageHandler<UpdateTabNameMessage, IMessage> {
    @Override
    public IMessage onMessage(UpdateTabNameMessage message, MessageContext context) {
        FMLCommonHandler.instance()
                .getWorldThread(context.netHandler)
                .addScheduledTask(() -> TabNameHandler.handle(message));
        return null;
    }
}
