package ru.downtimejournal.service;

public class EmptyMessageFilter extends MessageHandler {
    @Override protected void process(MessageContext context) {
        context.ignored = context.message.text() == null || context.message.text().isBlank();
    }
}
