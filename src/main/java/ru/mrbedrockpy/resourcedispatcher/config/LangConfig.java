package ru.mrbedrockpy.resourcedispatcher.config;

import ru.mrbedrockpy.bedrocklib.config.annotation.Config;
import ru.mrbedrockpy.bedrocklib.config.annotation.ConfigField;

@Config(name = "lang.yml")
public class LangConfig {

    @Config(name = "resource-pack")
    public static class ResourcePack {

        @ConfigField(name = "built-success")
        public static String BUILT_SUCCESS = "Resource pack successfully built!";

        @ConfigField(name = "built-failed")
        public static String BUILT_FAILED = "Failed to build the resource pack!";

        @ConfigField(name = "sent")
        public static String SENT = "Resource pack sent!";

        @ConfigField(name = "declined")
        public static String DECLINED = "You declined the resource pack!";

        @ConfigField(name = "unavailable")
        public static String UNAVAILABLE = "Resource pack temporarily unavailable!";

        @ConfigField(name = "prompt")
        public static String PROMPT = "Please download the resource pack to continue.";

        @ConfigField(name = "send-failed")
        public static String SEND_FAILED = "Failed to send the resource pack!";

        @ConfigField(name = "sent-to-player")
        public static String SENT_TO_PLAYER = "Resource pack sent to player: {player}";

        @ConfigField(name = "send-failed-log")
        public static String SEND_FAILED_LOG = "Failed to send resource pack to player {player}: {error}";
    }

    @Config(name = "system")
    public static class System {

        @ConfigField(name = "reload")
        public static String RELOAD = "Configuration successfully reloaded!";

        @ConfigField(name = "http-stopped")
        public static String HTTP_STOPPED = "Resource pack HTTP server stopped.";

        @ConfigField(name = "http-started")
        public static String HTTP_STARTED = "Resource pack HTTP server started at {url}";

        @ConfigField(name = "http-failed")
        public static String HTTP_FAILED = "Failed to start resource pack HTTP server: {error}";

        @ConfigField(name = "ip-detect-failed")
        public static String IP_DETECT_FAILED = "Failed to detect external IP, using localhost";
    }

}
