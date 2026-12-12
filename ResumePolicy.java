package com.jdebardi.wankit;

final class ResumePolicy {
    static boolean restore(boolean wanted,boolean permitted,boolean unlocked){
        return wanted&&permitted&&unlocked;
    }
    // elapsedRealtime includes suspend, uptimeMillis excludes it.
    static boolean slept(long elapsed,long uptime){
        return elapsed-uptime>=5000;
    }
}
