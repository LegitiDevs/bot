package net.legitimoose.bot.http.endpoint;

import static net.legitimoose.bot.LegitimooseBot.LOGGER;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.legitimoose.bot.chat.GameChatHandler;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

public class PlayersEndpoint {
    private final Pattern listallPattern = Pattern.compile("\\[(.*)] \\(\\d*\\): (.*)");
    private static Map<String, List<String>> cachedListall = new HashMap<>();

    public JsonArray handleRequest() {
        JsonArray response = new JsonArray();
        getListall().forEach((uuid, usernames) -> {
            JsonObject world = new JsonObject();
            JsonArray players = new JsonArray();
            for (String username : usernames) {
                players.add(username);
            }

            world.addProperty("world", uuid);
            world.add("players", players);
            response.add(world);
        });
        return response;
    }

    public JsonObject handleRequest(String uuid) {
        JsonObject response = new JsonObject();
        getListall().forEach((worldUuid, usernames) -> {
            if (!worldUuid.equals(uuid)) return;

            JsonArray players = new JsonArray();
            for (String username : usernames) {
                players.add(username);
            }
            response.add("players", players);
        });
        return response;
    }

    /// @return Map of world uuid and list of players
    public Map<String, List<String>> getListall() {
        Map<String, List<String>> listall = new HashMap<>();
        List<Component> messages = getListallString();

        for (Component worldMessage : messages) {
            String worldString = worldMessage.getString();
            if (worldString.equals("Slow down!")) {
                return cachedListall;
            }
            Matcher matcher = listallPattern.matcher(worldString);
            if (!matcher.matches()) continue;

            List<String> usernames = new ArrayList<>();
            for (String user : matcher.group(2).split(", ", -1)) {
                int separator = user.indexOf("| ");

                String username = separator >= 0 ? user.substring(separator + 2) : user;
                usernames.add(username);
            }

            String uuid;
            String worldCommand =
                    ((ClickEvent.SuggestCommand) worldMessage.getStyle().getClickEvent()).command();
            if (worldCommand.equals("/lobby")) {
                uuid = "lobby";
            } else uuid = worldCommand.substring(7);

            listall.put(uuid, usernames);
        }
        if (!listall.isEmpty()) {
            cachedListall = listall;
        }
        return listall.isEmpty() ? cachedListall : listall;
    }

    public List<Component> getListallString() {
        // Get /listall and output
        GameChatHandler.getInstance().lastMessages.clear();
        Minecraft.getInstance().player.connection.sendCommand("listall");
        try {
            TimeUnit.SECONDS.sleep(1);
        } catch (InterruptedException e) {
            LOGGER.error(e.getMessage());
        }
        return GameChatHandler.getInstance().lastMessages;
    }
}
