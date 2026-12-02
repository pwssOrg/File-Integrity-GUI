package org.pwss.exception;

import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.SwingUtilities;

import org.pwss.controller.util.NavigationContext;
import org.pwss.navigation.NavigationEvents;
import org.pwss.navigation.Screen;
import org.pwss.service.network.PwssHttpClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Base exception class for exceptions in the PWSS system.
 * All custom exceptions should extend this class to ensure consistency.
 * <p>
 * The class also owns the shared handling of authorization failures. When the
 * backend answers a request with {@code 401 Unauthorized}, the user's session
 * has expired (or was never valid), so the GUI must send the user back to the
 * login screen. Services do that by wrapping the exception they throw in
 * {@link #withLoginRedirect(PWSSbaseException)}:
 *
 * <pre>{@code
 * case 401 -> throw PWSSbaseException.withLoginRedirect(
 *         new StartFullScanException("User not authorized to perform this action."));
 * }</pre>
 *
 * Callers that catch the exception can use {@link #requiresLoginRedirect(Throwable)}
 * to find out that the redirect is already happening, so they do not show an
 * extra error dialog on top of the login screen.
 *
 * @author PWSS ORG
 */
public abstract class PWSSbaseException extends Exception {

    /**
     * The message shown on the login screen after an expired session sent the
     * user back to it.
     */
    public static final String SESSION_EXPIRED_MESSAGE = "Your session has expired.\nPlease log in again.";

    /**
     * The {@link NavigationContext} key that tells the login screen it was
     * opened because the session expired. Its value is {@link Boolean#TRUE}.
     */
    public static final String SESSION_EXPIRED_CONTEXT_KEY = "sessionExpired";

    /**
     * Logger for the shared login-redirect handling.
     */
    private static final Logger log = LoggerFactory.getLogger(PWSSbaseException.class);

    /**
     * True from the moment the user is sent to the login screen until the next
     * successful login (see {@link #resetLoginRedirect()}).
     * Several requests can fail with 401 at about the same time (for example
     * the live feed poll and a button action); this flag makes sure the user is
     * redirected, and told about it, only once.
     */
    private static final AtomicBoolean redirectInProgress = new AtomicBoolean(false);

    /**
     * Whether this exception was caused by an authorization failure that sent
     * the user back to the login screen.
     */
    private boolean loginRedirectRequired;

    /**
     * Constructs a new {@code PWSSbaseException} with no detail message.
     */
    public PWSSbaseException() {
        super();
    }

    /**
     * Constructs a new {@code PWSSbaseException} with the specified detail message.
     *
     * @param message The detail message (which is saved for later retrieval by the
     *                {@link #getMessage()} method).
     */
    public PWSSbaseException(String message) {
        super(message + "\nPWSS-FE @Exception");
    }

    /**
     * Constructs a new PWSSbaseException with the specified cause and a
     * detail message of
     * <tt>(cause==null ? null : cause.toString())</tt> (which typically contains
     * the class and detail message
     * of <tt>cause</tt>).
     *
     * @param cause The cause (which is saved for later retrieval by the getCause
     *              method). A null value is
     *              permitted,
     *              and indicates that the cause is nonexistent or unknown.
     */
    public PWSSbaseException(Throwable cause) {
        super(cause);
    }

    /**
     * Constructs a new PWSSbaseException with the specified detail message
     * and cause.
     *
     * @param message The detail message (which is saved for later retrieval by the
     *                getMessage method).
     * @param cause   The cause (which is saved for later retrieval by the getCause
     *                method). A null value is
     *                permitted,
     *                and indicates that the cause is nonexistent or unknown.
     */
    public PWSSbaseException(String message, Throwable cause) {
        super(message + "\nPWSS-FE @Exception", cause);
    }

    /**
     * Tells whether this exception was caused by an authorization failure that
     * sends the user back to the login screen.
     *
     * @return {@code true} if the session expired and the user is being
     *         redirected to the login screen, otherwise {@code false}.
     */
    public final boolean isLoginRedirectRequired() {
        return loginRedirectRequired;
    }

    /**
     * Marks the given exception as an authorization failure and redirects the
     * user to the login screen.
     * <p>
     * Use this only where the backend has rejected the request because the user
     * is not authorized (HTTP 401), which in practice means the session expired.
     * Do not use it for other errors, such as a wrong endpoint code (403) or a
     * server error (500).
     * <p>
     * The method returns the same exception, so it can be thrown in one
     * statement and keeps its specific type for the caller's {@code throws}
     * clause:
     *
     * <pre>{@code
     * throw PWSSbaseException.withLoginRedirect(new StopScanException("..."));
     * }</pre>
     *
     * @param exception The exception to mark. Must not be {@code null}.
     * @param <T>       The specific exception type.
     * @return The same exception, marked as requiring a login redirect.
     */
    public static <T extends PWSSbaseException> T withLoginRedirect(T exception) {
        // Private fields cannot be reached through a type variable, so go through the base type
        final PWSSbaseException base = exception;
        base.loginRedirectRequired = true;
        log.info("Authorization failed ({}), redirecting to the login screen", exception.getClass().getSimpleName());
        redirectToLogin();
        return exception;
    }

    /**
     * Tells whether the given throwable, or any of its causes, is a
     * {@code PWSSbaseException} that has already sent the user back to the
     * login screen.
     * <p>
     * The causes are checked as well because exceptions thrown inside a
     * {@code SwingWorker} or {@code CompletableFuture} reach the caller wrapped
     * in an {@code ExecutionException}.
     * <p>
     * Callers use this to skip their own error dialog, since the login screen
     * already tells the user that the session expired.
     *
     * @param throwable The caught throwable. May be {@code null}.
     * @return {@code true} if a login redirect is already handling the error.
     */
    public static boolean requiresLoginRedirect(Throwable throwable) {
        Throwable current = throwable;
        // Bounded walk, in case of a cause cycle
        for (int depth = 0; current != null && depth < 10; depth++) {
            if (current instanceof PWSSbaseException pwssException && pwssException.isLoginRedirectRequired()) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    /**
     * Ends the current session and shows the login screen with a message that
     * the session has expired.
     * <p>
     * It is safe to call from any thread: navigation always runs on the Swing
     * Event Dispatch Thread. Once the user has been sent to the login screen,
     * further calls are ignored until {@link #resetLoginRedirect()} is called
     * after the next successful login, so the user sees the login screen and
     * the message only once.
     * <p>
     * Prefer {@link #withLoginRedirect(PWSSbaseException)} when throwing an
     * exception. Call this method directly only where an authorization failure
     * is detected without throwing a {@code PWSSbaseException}.
     */
    public static void redirectToLogin() {
        if (!redirectInProgress.compareAndSet(false, true)) {
            log.debug("Login redirect already done, waiting for the user to log in again");
            return;
        }
        // Drop the expired session cookie so the next login starts a new session
        PwssHttpClient.getInstance().clearSession();

        SwingUtilities.invokeLater(() -> {
            try {
                NavigationContext context = new NavigationContext();
                context.put(SESSION_EXPIRED_CONTEXT_KEY, Boolean.TRUE);
                NavigationEvents.navigateTo(Screen.LOGIN, context);
            } catch (RuntimeException e) {
                // Navigation failed, so allow the next authorization failure to try again
                redirectInProgress.set(false);
                throw e;
            }
        });
    }

    /**
     * Re-arms the login redirect after the user has logged in again.
     * <p>
     * The login screen calls this after a successful login. Until then, any
     * further authorization failures are ignored by {@link #redirectToLogin()},
     * because the user is already on the login screen.
     */
    public static void resetLoginRedirect() {
        redirectInProgress.set(false);
    }
}
