package com.example.lowercasecommands;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;

public class LowercaseCommandsClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        LowercaseConfig.load();
        ClientSendMessageEvents.MODIFY_COMMAND.register(CommandFixer::fix);
    }
}
