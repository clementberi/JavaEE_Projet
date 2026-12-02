package com.philosophers.supervisor;

/** État d'une fourchette ; philosopherId vaut null quand elle est libre. */
public record Fork(int id, boolean free, Integer philosopherId) {
}
