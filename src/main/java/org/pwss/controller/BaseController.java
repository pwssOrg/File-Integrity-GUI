package org.pwss.controller;

import org.pwss.controller.util.NavigationContext;
import org.pwss.exception.PWSSbaseException;
import org.pwss.view.screen.BaseScreen;


/**
 * An abstract base class for controllers in the application.
 * Provides a common structure for managing a `BaseScreen` view and initializing event listeners.
 *
 * @author PWSS ORG
 */
public abstract class BaseController<Screen extends BaseScreen> {
    /**
     * The view instance managed by this controller.
     * Represents the UI component associated with this controller.
     */
    protected Screen screen;
    /**
     * The navigation context for passing data between different parts of the application during navigation.
     */
    private NavigationContext context;
    /**
     * Logger instance for logging purposes.
     */
    private final org.slf4j.Logger log;
    /**
     * Constructs a `BaseController` with the specified view.
     * Initializes the view and sets up event listeners.
     *
     * @param screen The `Screen` instance to be managed by this controller.
     */
    public BaseController(Screen screen) {
        this.screen = screen;
        this.log = org.slf4j.LoggerFactory.getLogger(BaseController.class);
        // Run onCreate lifecycle method
        onCreate();
        // Initialize event listeners
        initListeners();
    }
    /**
     * Retrieves the current navigation context.
     *
     * @return The `NavigationContext` instance associated with this controller.
     */
    protected NavigationContext getContext() {
        return context;
    }
    /**
     * Sets the navigation context for the controller.
     *
     * @param context
     */
    public void setContext(NavigationContext context) {
        this.context = context;
    }
    /**
     * Abstract method to initialize event listeners for the Screen.
     * Subclasses must provide an implementation for this method.
     */
    abstract void initListeners();
    /**
     * Abstract method to refresh or update the view.
     * Subclasses must provide an implementation for this method.
     */
    abstract void refreshView();
    /**
     * Method to reload or refresh data displayed in the view.
     * Subclasses can override this method to provide specific data reloading logic.
     */
    public void reloadData() {
        log.debug("reloadData called for {}", screen.getScreenName());
    }

    /**
     * Tells whether a caught error is an authorization failure that has
     * already sent the user back to the login screen.
     * <p>
     * Controllers call this in their catch blocks and skip their own error
     * dialog when it returns {@code true}. The login screen already tells the
     * user that the session expired, so a second dialog would only confuse them.
     *
     * @param error The caught error. May be {@code null}.
     * @return {@code true} if the error is handled by the login redirect.
     * @see PWSSbaseException#requiresLoginRedirect(Throwable)
     */
    protected final boolean isHandledByLoginRedirect(Throwable error) {
        if (PWSSbaseException.requiresLoginRedirect(error)) {
            log.debug("{}: session expired, the error is handled by the login redirect", screen.getScreenName());
            return true;
        }
        return false;
    }

    /**
     * Retrieves the view managed by this controller.
     *
     * @return The `Screen` instance representing the managed view.
     */
    public Screen getScreen() {
        return screen;
    }
    /**
     * Method called when the view is shown.
     * Subclasses can override this method to perform actions when the view becomes visible.
     */
    public void onShow() {
        log.debug("onShow called for {}", screen.getScreenName());
    }

    /**
     * Method called when the view is created.
     * Subclasses can override this method to perform actions during the creation of the view.
     */
    public void onCreate() {
        log.debug("onCreate called for {}", screen.getScreenName());
    }
}
