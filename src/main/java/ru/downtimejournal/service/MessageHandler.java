package ru.downtimejournal.service;

public abstract class MessageHandler {
    protected MessageHandler next;
    public MessageHandler then(MessageHandler handler) { next = handler; return handler; }
    public final void handle(MessageContext context) {
        process(context);
        if (next != null && !context.ignored) next.handle(context);
    }
    protected abstract void process(MessageContext context);
}
