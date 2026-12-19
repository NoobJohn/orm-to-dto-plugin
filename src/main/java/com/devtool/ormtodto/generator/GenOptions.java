package com.devtool.ormtodto.generator;

public class GenOptions {

    public boolean useDescription = true;

    public boolean customTypesAsString = true;

    public boolean fromAttributes = true;

    public static GenOptions defaults() {
        return new GenOptions();
    }
}
