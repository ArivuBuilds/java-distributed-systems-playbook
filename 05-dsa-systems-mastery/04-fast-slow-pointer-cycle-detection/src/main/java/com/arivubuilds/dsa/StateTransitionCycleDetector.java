package com.arivubuilds.dsa;

import java.util.Objects;

/**
 * Fast and slow pointer (Floyd's tortoise-and-hare) cycle detector for deterministic
 * single-successor state chains and index-encoded transition tables.
 */
public final class StateTransitionCycleDetector {

    private static final int END_STATE = -1;

    private StateTransitionCycleDetector() {
    }

    public record CycleAnalysis(boolean hasCycle, int meetingState, int entryState, int stepsTaken) {
        public static CycleAnalysis acyclic(int stepsTaken) {
            return new CycleAnalysis(false, END_STATE, END_STATE, stepsTaken);
        }
    }

    public static CycleAnalysis detectCycle(int[] nextState, int startState, int maxSteps) {
        Objects.requireNonNull(nextState, "nextState must not be null");
        if (maxSteps <= 0) {
            throw new IllegalArgumentException("maxSteps must be positive");
        }
        validateState(nextState.length, startState);

        int slow = startState;
        int fast = startState;
        int steps = 0;

        while (steps < maxSteps) {
            slow = step(nextState, slow);
            if (slow == END_STATE) {
                return CycleAnalysis.acyclic(steps + 1);
            }

            int fastOnce = step(nextState, fast);
            if (fastOnce == END_STATE) {
                return CycleAnalysis.acyclic(steps + 1);
            }
            fast = step(nextState, fastOnce);
            if (fast == END_STATE) {
                return CycleAnalysis.acyclic(steps + 1);
            }

            steps++;
            if (slow == fast) {
                int entry = findCycleEntry(nextState, startState, slow, maxSteps);
                return new CycleAnalysis(true, slow, entry, steps);
            }
        }

        throw new IllegalStateException("Exceeded maxSteps (" + maxSteps + ") during cycle scan");
    }

    private static int findCycleEntry(int[] nextState, int startState, int meetingState, int maxSteps) {
        int ptr1 = startState;
        int ptr2 = meetingState;
        int guard = 0;
        while (ptr1 != ptr2 && guard++ < maxSteps) {
            ptr1 = step(nextState, ptr1);
            ptr2 = step(nextState, ptr2);
        }
        return ptr1;
    }

    private static int step(int[] nextState, int currentState) {
        if (currentState == END_STATE) {
            return END_STATE;
        }
        validateState(nextState.length, currentState);
        int next = nextState[currentState];
        if (next != END_STATE) {
            validateState(nextState.length, next);
        }
        return next;
    }

    private static void validateState(int tableSize, int state) {
        if (state < 0 || state >= tableSize) {
            throw new IllegalArgumentException("State out of bounds [0, " + tableSize + "): " + state);
        }
    }
}