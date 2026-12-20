package jp.axer.cocoainput.util;

import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.FormattedCharSink;

/** Applies underline and bold clause styling during rendering without writing section signs into widget text. */
public final class PreeditCharSequence implements FormattedCharSequence {
    private final FormattedCharSequence delegate;
    private final int baseOffset;
    private final int preeditStart;
    private final int preeditEnd;
    private final int clauseStart;
    private final int clauseEnd;
    private final boolean highlightClause;

    public PreeditCharSequence(FormattedCharSequence delegate, int baseOffset, int preeditStart, int preeditLength,
                               int clauseStart, int clauseLength, boolean highlightClause) {
        this.delegate = delegate;
        this.baseOffset = baseOffset;
        this.preeditStart = preeditStart;
        this.preeditEnd = preeditStart + Math.max(0, preeditLength);
        this.clauseStart = preeditStart + Math.max(0, clauseStart);
        this.clauseEnd = this.clauseStart + Math.max(0, clauseLength);
        this.highlightClause = highlightClause;
    }

    @Override
    public boolean accept(FormattedCharSink sink) {
        return delegate.accept((index, style, codePoint) -> {
            int pos = baseOffset + index;
            Style styled = style;
            if (pos >= preeditStart && pos < preeditEnd) {
                styled = styled.withUnderlined(true);
                if (highlightClause && pos >= clauseStart && pos < clauseEnd) {
                    styled = styled.withBold(true);
                }
            }
            return sink.accept(index, styled, codePoint);
        });
    }
}
