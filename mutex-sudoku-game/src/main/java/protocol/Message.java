package protocol;

import game.Difficulty;

/**
 * All messages exchanged between peers.
 * Sealed, so the compiler reports any switch that forgets a new message type.
 */
public sealed interface Message {

    record JoinRequest(String peerId) implements Message {}

    record JoinAck(String peerId, long seed, Difficulty difficulty) implements Message {}

    record ProgressUpdate(String peerId, int correctCount, int mistakes) implements Message {}

    record PlayerFinished(String peerId, long finishedAtMillis) implements Message {}

    record PlayerLost(String peerId) implements Message {}

    record GameOver(String winnerId) implements Message {}
}
