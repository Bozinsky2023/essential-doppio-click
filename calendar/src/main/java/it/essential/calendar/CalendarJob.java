package it.essential.calendar;

import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.provider.CalendarContract;

/** Runs when the phone calendar changes, for example after a sync with Hotmail. */
public class CalendarJob extends JobService {

    /** Starts waiting for changes, unless a job is already waiting. */
    static void ensure(Context context) {
        if (Events.allowed(context)
                && context.getSystemService(JobScheduler.class).getAllPendingJobs().isEmpty()) {
            schedule(context, 0);
        }
    }

    static void cancel(Context context) {
        context.getSystemService(JobScheduler.class).cancelAll();
    }

    private static void schedule(Context context, int id) {
        context.getSystemService(JobScheduler.class).schedule(
                new JobInfo.Builder(id, new ComponentName(context, CalendarJob.class))
                        .addTriggerContentUri(new JobInfo.TriggerContentUri(CalendarContract.CONTENT_URI,
                                JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS))
                        .setTriggerContentUpdateDelay(1000)
                        .setTriggerContentMaxDelay(10000)
                        .build());
    }

    @Override
    public boolean onStartJob(JobParameters params) {
        // A job waits for one change only. The next one has the other id, so it does not stop this one.
        schedule(this, 1 - params.getJobId());
        CalendarWidget.refresh(this, () -> jobFinished(params, false));
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters params) {
        return false;
    }
}
