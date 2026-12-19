package jp.axer.cocoainput.plugin;

/** Implemented by the optional EMI mixin, without a hard dependency on EMI. */
public interface EmiInput {
    void cocoainput$setComposing(boolean composing);
}
