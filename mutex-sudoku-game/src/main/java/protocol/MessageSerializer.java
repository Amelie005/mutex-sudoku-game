package protocol;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public final class MessageSerializer {

    private static final String TYPE_FIELD = "type";
    private static final Gson GSON = new Gson();

    private MessageSerializer() {}

    public static String serialize(Message message) {
        JsonObject json = GSON.toJsonTree(message).getAsJsonObject();
        json.addProperty(TYPE_FIELD, typeOf(message).name());
        return GSON.toJson(json);
    }

    public static Message deserialize(String json) {
        try {
            JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
            MessageType type = MessageType.valueOf(obj.get(TYPE_FIELD).getAsString());
            return switch (type) {
                case JOIN_REQUEST -> GSON.fromJson(obj, Message.JoinRequest.class);
                case JOIN_ACK -> GSON.fromJson(obj, Message.JoinAck.class);
                case PROGRESS_UPDATE -> GSON.fromJson(obj, Message.ProgressUpdate.class);
                case PLAYER_FINISHED -> GSON.fromJson(obj, Message.PlayerFinished.class);
                case PLAYER_LOST -> GSON.fromJson(obj, Message.PlayerLost.class);
                case GAME_OVER -> GSON.fromJson(obj, Message.GameOver.class);
            };
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Invalid message: " + json, e);
        }
    }

    private static MessageType typeOf(Message message) {
        return switch (message) {
            case Message.JoinRequest m -> MessageType.JOIN_REQUEST;
            case Message.JoinAck m -> MessageType.JOIN_ACK;
            case Message.ProgressUpdate m -> MessageType.PROGRESS_UPDATE;
            case Message.PlayerFinished m -> MessageType.PLAYER_FINISHED;
            case Message.PlayerLost m -> MessageType.PLAYER_LOST;
            case Message.GameOver m -> MessageType.GAME_OVER;
        };
    }
}