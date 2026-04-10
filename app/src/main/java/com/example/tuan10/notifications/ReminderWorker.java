package com.example.tuan10.notifications;

import android.Manifest;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;

import androidx.annotation.NonNull;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;
import androidx.core.content.ContextCompat;
import androidx.work.Data;
import androidx.work.ExistingWorkPolicy;
import androidx.work.OneTimeWorkRequest;
import androidx.work.WorkManager;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.tuan10.MainActivity;
import com.example.tuan10.R;

import java.util.concurrent.TimeUnit;

public class ReminderWorker extends Worker {
    public static final String KEY_MOVIE_TITLE = "movie_title";
    public static final String KEY_THEATER_NAME = "theater_name";
    public static final String KEY_START_TIME = "start_time";

    public ReminderWorker(@NonNull android.content.Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        String movieTitle = getInputData().getString(KEY_MOVIE_TITLE);
        String theaterName = getInputData().getString(KEY_THEATER_NAME);

        if (movieTitle == null || theaterName == null) {
            return Result.failure();
        }

        Intent intent = new Intent(getApplicationContext(), MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        PendingIntent pendingIntent = PendingIntent.getActivity(
                getApplicationContext(),
                movieTitle.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );

        NotificationCompat.Builder builder = new NotificationCompat.Builder(getApplicationContext(), NotificationHelper.CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Sắp đến giờ chiếu")
                .setContentText(movieTitle + " tại " + theaterName + " chuẩn bị bắt đầu.")
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent);

        NotificationManagerCompat managerCompat = NotificationManagerCompat.from(getApplicationContext());
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(getApplicationContext(), Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return Result.success();
        }

        managerCompat.notify((int) System.currentTimeMillis(), builder.build());
        return Result.success();
    }

    public static void schedule(android.content.Context context,
                                String ticketId,
                                String movieTitle,
                                String theaterName,
                                long showTimeMillis) {
        long triggerAt = showTimeMillis - TimeUnit.MINUTES.toMillis(30);
        long delay = Math.max(0L, triggerAt - System.currentTimeMillis());

        Data data = new Data.Builder()
                .putString(KEY_MOVIE_TITLE, movieTitle)
                .putString(KEY_THEATER_NAME, theaterName)
                .putLong(KEY_START_TIME, showTimeMillis)
                .build();

        OneTimeWorkRequest request = new OneTimeWorkRequest.Builder(ReminderWorker.class)
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .setInputData(data)
                .build();

        WorkManager.getInstance(context)
                .enqueueUniqueWork("ticket_reminder_" + ticketId, ExistingWorkPolicy.REPLACE, request);
    }
}

