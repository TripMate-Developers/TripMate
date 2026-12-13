package com.example.tripmate;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

/**
 * Keeps track of who is signed in. A session is created on a successful login
 * and removed completely on logout.
 */
public final class SessionManager {
    private static final String PREFS = "tripmate_session";
    private static final String KEY_USER = "username";

    private SessionManager() { }

    private static SharedPreferences prefs(Context c) {
        return c.getApplicationContext().getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    /** Starts a session for the given user. */
    public static void login(Context c, String username) {
        prefs(c).edit().putString(KEY_USER, username).apply();
    }

    /** Returns the signed-in username, or null when nobody is signed in. */
    public static String getUser(Context c) {
        return prefs(c).getString(KEY_USER, null);
    }

    public static boolean isLoggedIn(Context c) {
        String user = getUser(c);
        return user != null && !user.isEmpty();
    }

    /** Ends the session and removes every value stored for it. */
    public static void logout(Context c) {
        prefs(c).edit().clear().commit();
    }

    /** Intent that opens the Login screen and wipes the back stack. */
    public static Intent loginIntent(Context c) {
        Intent i = new Intent(c, LoginActivity.class);
        i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        return i;
    }

    /**
     * Call at the start of onCreate() in every protected screen:
     * if (!SessionManager.guard(this)) return;
     * Sends the user to Login when there is no active session.
     */
    public static boolean guard(Activity activity) {
        if (isLoggedIn(activity)) return true;
        activity.startActivity(loginIntent(activity));
        activity.finish();
        return false;
    }
}