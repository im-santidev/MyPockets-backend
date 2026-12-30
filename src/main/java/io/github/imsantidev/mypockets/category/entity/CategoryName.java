package io.github.imsantidev.mypockets.category.entity;

/**
 * Naming standard shared by categories and subcategories.
 */
public final class CategoryName {

    private CategoryName() {
    }

    /**
     * Removes extra spaces and capitalizes the first letter. The rest is kept as written, so acronyms
     * and proper nouns are not damaged.
     */
    public static String normalize(String name) {
        String clean = name.trim().replaceAll("\\s+", " ");
        if (clean.isEmpty()) {
            return clean;
        }
        int first = clean.codePointAt(0);
        return Character.toString(Character.toUpperCase(first)) + clean.substring(Character.charCount(first));
    }
}
