package sircow.sunshinegrace;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.util.logging.Logger;

public class Constants {
    public static final String MOD_ID = "sunshinegrace";
    public static final String MOD_NAME = "Sunshine Grace";
    public static final Logger LOG = Logger.getLogger(MOD_NAME);
    public static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
}
