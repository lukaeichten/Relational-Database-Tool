package io.github.lukaeichten.rdml.ide.diagram;

/**
 * Turns RDML names into ID proposals for Sprotty elements.
 *
 * <p>The Sprotty client uses element IDs in DOM ids and CSS selectors, where RDML names (which may
 * contain spaces and punctuation, e.g. {@code date of birth}) are not safe.
 */
public final class IdProposals {

    private IdProposals() {
    }

    /**
     * Builds an ID proposal from a kind prefix and a display name.
     *
     * <p>The result is only a proposal: pass it to the {@code IdCache}, which makes it unique.
     *
     * @param kind short element kind, e.g. {@code "entity"}
     * @param name the display name, without quotes
     * @return {@code kind_name} with every character outside {@code [A-Za-z0-9_-]} replaced by
     * {@code _}
     */
    public static String of(String kind, String name) {
        return kind + "_" + name.replaceAll("[^A-Za-z0-9_-]", "_");
    }
}
