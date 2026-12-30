package es.ulpgc.is2.presencia.frontend.shared.infrastructure;

import javax.swing.SwingWorker;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

/** Runs blocking work outside the Swing thread and delivers the outcome back on it. */
public final class AsyncTask {
    private AsyncTask() {
    }

    public static <T> void run(Callable<T> task, Consumer<T> onSuccess, Consumer<String> onError) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                T result;
                try {
                    result = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (ExecutionException e) {
                    onError.accept(e.getCause().getMessage());
                    return;
                }
                onSuccess.accept(result);
            }
        }.execute();
    }
}
