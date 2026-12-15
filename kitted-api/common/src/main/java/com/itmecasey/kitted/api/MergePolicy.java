package com.itmecasey.kitted.api;

/** How the sizes of several definitions of one slot combine. */
public enum MergePolicy {
    /** The highest requested size wins. */
    HIGHEST,
    /** This definition's size is added on top. */
    ADD
}
