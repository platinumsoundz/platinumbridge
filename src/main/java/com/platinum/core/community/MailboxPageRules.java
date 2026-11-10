package com.platinum.core.community;

/** Stable bounded page arithmetic for the 36-message mailbox UI. */
public final class MailboxPageRules {
    public static final int PAGE_SIZE = 36;
    private MailboxPageRules() { }

    public static int pageCount(int messageCount) {
        int count=Math.max(0,messageCount);
        return Math.max(1,(count+PAGE_SIZE-1)/PAGE_SIZE);
    }

    public static int clampPage(int requestedPage,int messageCount) {
        return Math.max(0,Math.min(requestedPage,pageCount(messageCount)-1));
    }

    /** Newest-first view: returns the underlying oldest-first inbox index, or -1. */
    public static int messageIndex(int page,int visibleIndex,int messageCount) {
        if(visibleIndex<0||visibleIndex>=PAGE_SIZE)return -1;
        int index=messageCount-1-(Math.max(0,page)*PAGE_SIZE+visibleIndex);
        return index>=0&&index<messageCount?index:-1;
    }
}
