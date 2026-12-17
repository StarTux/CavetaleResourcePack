package com.cavetale.cavetaleresourcepack.itemmodel;

import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

/**
 * Choose a model by an item property.
 *
 * See https://minecraft.wiki/w/Items_model_definition#select
 */
@Setter
public final class ItemModelSelect extends ItemModel {
    private final String property;
    private Integer index;
    private final List<Case> cases = new ArrayList<>();
    private ItemModel fallback;

    public ItemModelSelect(final String property) {
        super("minecraft:select");
        this.property = property;
    }

    /** Select by the custom model data string at the index. */
    public static ItemModelSelect customModelData(final int index) {
        final ItemModelSelect result = new ItemModelSelect("minecraft:custom_model_data");
        result.index = index;
        return result;
    }

    @RequiredArgsConstructor
    public static final class Case {
        public final String when;
        public final ItemModel model;
    }

    public void addCase(final String when, final ItemModel model) {
        cases.add(new Case(when, model));
    }
}
