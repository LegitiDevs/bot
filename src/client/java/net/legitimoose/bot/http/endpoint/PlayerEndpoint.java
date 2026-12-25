package net.legitimoose.bot.http.endpoint;

import static com.mongodb.client.model.Filters.eq;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import net.legitimoose.bot.scraper.Database;
import net.legitimoose.bot.scraper.Player;
import net.legitimoose.bot.scraper.Rank;
import net.legitimoose.bot.util.McUtil;
import org.bson.Document;
import org.jspecify.annotations.NonNull;

public class PlayerEndpoint {
    private final Pattern listallPattern = Pattern.compile("\\[(.*)] \\(\\d*\\): (.*)");

    public JsonArray handleRequest() {
        JsonArray response = new JsonArray();
        Map<String, String> usernames = getPlayers();

        for (String username : usernames.keySet()) {
            try {
                if (Database.getPlayers().countDocuments(new Document("name", username)) == 0) {
                    new Player(
                                    McUtil.getUuid(username),
                                    username,
                                    Rank.Unknown,
                                    List.of(),
                                    new Player.Streak(1, false),
                                    Instant.EPOCH,
                                    0)
                            .write();
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        for (Player dbPlayer : Database.getPlayers().find()) {
            JsonObject player = new JsonObject();
            try {
                Rank rank;
                if (dbPlayer == null) {
                    rank = Rank.Unknown;
                } else {
                    player.addProperty("streak", dbPlayer.streak().days());
                    player.addProperty("legiticoins", dbPlayer.legiticoins());
                    rank = dbPlayer.rank();
                }

                boolean online = false;
                String world = "";
                if (usernames.get(dbPlayer.name()) != null) {
                    online = true;
                    world = usernames.get(dbPlayer.name());
                }

                player.addProperty("uuid", dbPlayer.uuid());
                player.addProperty("name", dbPlayer.name());
                player.addProperty("rank", rank.toString());
                player.addProperty("online", online);
                player.addProperty("world", world);
                if (dbPlayer.last_joined() != Instant.EPOCH) {
                    player.addProperty("last_seen", dbPlayer.last_joined().toString());
                }
                response.add(player);
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        return response;
    }

    public JsonObject handleRequest(String uuid) {
        JsonObject response = new JsonObject();
        Map<String, String> usernames = getPlayers();

        for (String username : usernames.keySet()) {
            try {
                if (Database.getPlayers().countDocuments(new Document("name", username)) == 0) {
                    new Player(
                                    McUtil.getUuid(username),
                                    username,
                                    Rank.Unknown,
                                    List.of(),
                                    new Player.Streak(1, false),
                                    Instant.EPOCH,
                                    0)
                            .write();
                }
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        }

        Player dbPlayer = Database.getPlayers().find(eq("uuid", uuid)).first();
        try {
            boolean online = false;
            String world = "";
            if (usernames.get(dbPlayer.name()) != null) {
                online = true;
                world = usernames.get(dbPlayer.name());
            }

            response.addProperty("uuid", dbPlayer.uuid());
            response.addProperty("name", dbPlayer.name());
            response.addProperty("rank", dbPlayer.rank().toString());
            response.addProperty("streak", dbPlayer.streak().days());
            response.addProperty("online", online);
            response.addProperty("world", world);
            if (dbPlayer.last_joined() != Instant.EPOCH) {
                response.addProperty("last_seen", dbPlayer.last_joined().toString());
            }
            response.addProperty("legiticoins", dbPlayer.legiticoins());
        } catch (Exception e) {
            throw new RuntimeException(e);
        }

        return response;
    }

    /**
     * @return A map of the player's username, and world uuid
     */
    private @NonNull Map<String, String> getPlayers() {
        Map<String, String> players = new HashMap<>();
        new PlayersEndpoint().getListall().forEach((uuid, usernames) -> {
            for (String username : usernames) {
                players.put(username, uuid);
            }
        });
        return players;
    }
}
