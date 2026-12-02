package de.dancefinalmusic.util;

/**
 * One playable step of a session: a dance plus which heap it is played for.
 *
 * <p>With 2 heaps a round expands from {@code [Samba, Cha-Cha-Cha]} to
 * {@code [Samba H1, Samba H2, Cha-Cha-Cha H1, Cha-Cha-Cha H2]}. Dances may have
 * a different heap count (for example Paso Doble only once), so the heap total
 * is stored on every step instead of being read globally.</p>
 */
public final class HeapStep {

    private final String dance;
    private final int heapIndex;
    private final int heapTotal;

    public HeapStep(String dance, int heapIndex, int heapTotal) {
        this.dance = dance;
        this.heapIndex = heapIndex;
        this.heapTotal = heapTotal;
    }

    public String getDance() {
        return dance;
    }

    /** 1-based index of this heap. */
    public int getHeapIndex() {
        return heapIndex;
    }

    /** Number of heaps this dance is played for. */
    public int getHeapTotal() {
        return heapTotal;
    }
}
