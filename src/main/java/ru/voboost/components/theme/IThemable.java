package ru.voboost.components.theme;

/**
 * Interface for components that support theme switching and propagation.
 *
 * <p>
 * This generic interface allows container view groups (like Section or Panel)
 * to propagate themes dynamically without knowing the exact subtype of their
 * children.
 *
 * <p><b>Implementation Notes:</b>
 * <ul>
 *   <li><b>Container components</b> (Screen, Panel, Section, Tabs): Override
 *       {@link #propagateTheme(Theme)} to call {@link #setTheme(Theme)} exactly once
 *       on a snapshot of their immediate {@link IThemable} children. Each child's setter owns
 *       propagation to its descendants.</li>
 *   <li><b>Leaf components</b> (Button, Checkbox, Text, Radio, Select): Implement
 *       {@link #propagateTheme(Theme)} either as an empty method when they render
 *       themselves (e.g. Text), or by delegating to a single child primitive via
 *       {@code primitive.setTheme(theme)} (e.g. Button, Checkbox, Radio, Select
 *       forward to their XxxPrimitive)</li>
 * </ul>
 *
 * <p><b>Thread Safety:</b> Implementations must ensure thread-safe access to
 * theme state. Consider using {@code volatile} or synchronized methods if
 * theme can be changed from multiple threads. In typical Android usage,
 * theme changes occur on the main thread only.
 */
public interface IThemable {
    /**
     * Sets the theme for this component.
     *
     * <p>Implementations should store the theme and trigger a visual update
     * (e.g., invalidate() for custom views).
     *
     * @param theme the theme to apply, never null in typical usage
     */
    void setTheme(Theme theme);

    /**
     * Returns the current theme set on this component, or null if none has been set.
     *
     * <p>Containers use this during late-child attach to decide whether to apply their own
     * state: a child that already has an explicit theme (e.g. one built via a typed adder)
     * keeps it; a fresh child with a null theme inherits the parent's current theme.
     *
     * @return the current theme, or null if not set
     */
    Theme getCurrentTheme();

    /**
     * Propagates the theme to all appropriate child components.
     *
     * <p>Container components should override this method to call {@code setTheme()} once on a
     * snapshot of their immediate {@link IThemable} children. They must not also invoke the
     * child's {@code propagateTheme()} or traverse through a non-themable wrapper.
     * Leaf components should leave this method empty or delegate to a single
     * child primitive via {@code primitive.setTheme(theme)}.
     *
     * @param theme the theme to propagate
     */
    void propagateTheme(Theme theme);
}
