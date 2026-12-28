package com.cavetale.cavetaleresourcepack.itemmodel;

import com.google.gson.annotations.SerializedName;

public final class TintSourceCustomModelData extends TintSource {
    private final int index;
    @SerializedName("default")
    private final int defaultValue;

    public TintSourceCustomModelData(final int index, final int defaultValue) {
        super("minecraft:custom_model_data");
        this.index = index;
        this.defaultValue = defaultValue;
    }
}
