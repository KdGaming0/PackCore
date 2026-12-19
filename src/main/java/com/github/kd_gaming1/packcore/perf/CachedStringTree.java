package com.github.kd_gaming1.packcore.perf;

import java.util.List;
import java.util.RandomAccess;
import org.jspecify.annotations.Nullable;

/**
 * Immutable, structurally validated string cache for pure-literal component trees.
 *
 * <p>A {@link CachedStringTree} is only accepted as a cache hit when:
 * <ol>
 *   <li>The node's sibling list has the exact same size as when cached.</li>
 *   <li>Every sibling at index {@code i} is the exact same object reference ({@code ==}).</li>
 *   <li>Every leaf sibling still has an empty sibling list.</li>
 *   <li>Every non-leaf sibling still holds the exact same {@link CachedStringTree} reference
 *       ({@code ==}), which itself recursively validates.</li>
 * </ol>
 *
 * <p>Because all fields are {@code final}, publishing a {@link CachedStringTree} reference across
 * threads is safely published under the Java Memory Model with zero synchronization overhead.
 */
public final class CachedStringTree {

    public static final int MAX_DEPTH = 16;

    /**
     * Adapter implemented by {@code MutableComponentMixin} (and by test doubles in unit tests).
     */
    public interface Node {
        /**
         * Returns the immutable literal text of this node's contents, or {@code null} if this
         * node's contents are dynamic or non-literal (e.g. translatable, keybind, score, NBT, or
         * custom mod contents).
         */
        @Nullable String packcore$literalText();

        /** Returns the live sibling list of this node. */
        List<?> packcore$siblings();

        /** Returns the currently cached tree on this node, or {@code null}. */
        @Nullable CachedStringTree packcore$getCachedString();

        /** Stores (or clears) the cached tree on this node. */
        void packcore$setCachedString(@Nullable CachedStringTree cache);
    }

    public final String value;
    private final Object[] siblings;
    private final @Nullable CachedStringTree @Nullable [] childCaches;

    private CachedStringTree(
            String value,
            Object[] siblings,
            @Nullable CachedStringTree @Nullable [] childCaches
    ) {
        this.value = value;
        this.siblings = siblings;
        this.childCaches = childCaches;
    }

    /**
     * Resolves the cached string for {@code root}, computing and caching it if the entire subtree
     * consists of pure literal {@link Node}s within {@link #MAX_DEPTH}.
     *
     * @return the exact string value, or {@code null} if the tree contains any dynamic/non-literal
     *     node, non-random-access sibling list, or exceeds {@link #MAX_DEPTH} (caller should fall
     *     back to vanilla {@code Component.getString()}).
     */
    public static @Nullable String getOrCompute(Node root) {
        String ownText = root.packcore$literalText();
        if (ownText == null) {
            return null;
        }

        List<?> sibs = root.packcore$siblings();
        if (sibs.isEmpty()) {
            // Tier 1: leaf fast-path — zero cache state, zero allocations, 100% live.
            // If siblings were previously cached and later cleared via getSiblings().clear(),
            // drop the stale tree so removed sibling references can be garbage collected.
            if (root.packcore$getCachedString() != null) {
                root.packcore$setCachedString(null);
            }
            return ownText;
        }
        if (!(sibs instanceof RandomAccess)) {
            return null;
        }

        CachedStringTree cached = root.packcore$getCachedString();
        if (cached != null && cached.isValid(sibs, 0)) {
            return cached.value;
        }

        CachedStringTree computed = build(ownText, sibs, 0);
        if (computed == null) {
            if (cached != null) {
                root.packcore$setCachedString(null);
            }
            return null;
        }

        root.packcore$setCachedString(computed);
        return computed.value;
    }

    private boolean isValid(List<?> liveSiblings, int depth) {
        if (depth > MAX_DEPTH) {
            return false;
        }
        int len = this.siblings.length;
        if (liveSiblings.size() != len) {
            return false;
        }
        @Nullable CachedStringTree[] expectedChildCaches = this.childCaches;
        for (int i = 0; i < len; i++) {
            Object liveChild = liveSiblings.get(i);
            if (liveChild != this.siblings[i]) {
                return false;
            }
            // All stored siblings are guaranteed to be Node instances (verified in build()).
            Node childNode = (Node) liveChild;
            List<?> childSibs = childNode.packcore$siblings();
            CachedStringTree expectedChildCache =
                    expectedChildCaches != null ? expectedChildCaches[i] : null;
            if (expectedChildCache == null) {
                if (!childSibs.isEmpty()) {
                    return false;
                }
            } else {
                if (childNode.packcore$getCachedString() != expectedChildCache) {
                    return false;
                }
                if (!expectedChildCache.isValid(childSibs, depth + 1)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static @Nullable CachedStringTree build(String ownText, List<?> sibs, int depth) {
        if (depth > MAX_DEPTH || !(sibs instanceof RandomAccess)) {
            return null;
        }

        int size = sibs.size();
        Object[] snapshot = new Object[size];
        @Nullable CachedStringTree[] childCaches = null;
        StringBuilder sb = new StringBuilder(Math.max(32, ownText.length() + size * 8));
        sb.append(ownText);

        for (int i = 0; i < size; i++) {
            Object rawChild = sibs.get(i);
            if (!(rawChild instanceof Node childNode)) {
                return null;
            }
            String childOwnText = childNode.packcore$literalText();
            if (childOwnText == null) {
                return null;
            }
            snapshot[i] = rawChild;

            List<?> childSibs = childNode.packcore$siblings();
            if (childSibs.isEmpty()) {
                sb.append(childOwnText);
            } else {
                if (!(childSibs instanceof RandomAccess)) {
                    return null;
                }
                CachedStringTree childCache = childNode.packcore$getCachedString();
                if (childCache == null || !childCache.isValid(childSibs, depth + 1)) {
                    childCache = build(childOwnText, childSibs, depth + 1);
                    if (childCache == null) {
                        return null;
                    }
                    childNode.packcore$setCachedString(childCache);
                }
                if (childCaches == null) {
                    childCaches = new CachedStringTree[size];
                }
                childCaches[i] = childCache;
                sb.append(childCache.value);
            }
        }

        return new CachedStringTree(sb.toString(), snapshot, childCaches);
    }
}
