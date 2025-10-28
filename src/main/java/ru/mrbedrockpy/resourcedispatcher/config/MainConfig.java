package ru.mrbedrockpy.resourcedispatcher.config;

import ru.mrbedrockpy.bedrocklib.config.annotation.Config;
import ru.mrbedrockpy.bedrocklib.config.annotation.ConfigField;

@Config(name = "config.yml")
public class MainConfig {

    @ConfigField(name = "ip")
    public static String IP_ADDRESS = "auto";

    @ConfigField(name = "port")
    public static int PORT = 8000;

}
