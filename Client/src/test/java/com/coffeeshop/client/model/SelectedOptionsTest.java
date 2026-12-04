package com.coffeeshop.client.model;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotEquals;

import java.util.Collections;
import java.util.List;
import org.junit.Test;

public final class SelectedOptionsTest {
    @Test
    public void identicalOptionsHaveStableHashAcrossInstances() {
        SelectedOptions first = options(Size.M, SugarLevel.FIFTY, IceLevel.LESS,
                Collections.singletonList(new Topping("pearls", "Trân châu", 7000)));
        SelectedOptions second = options(Size.M, SugarLevel.FIFTY, IceLevel.LESS,
                Collections.singletonList(new Topping("pearls", "Trân châu", 7000)));

        assertEquals(first.optionsHash(), second.optionsHash());
    }

    @Test
    public void differentSizeChangesHash() {
        assertNotEquals(options(Size.S, SugarLevel.HUNDRED, IceLevel.NORMAL,
                        Collections.emptyList()).optionsHash(),
                options(Size.M, SugarLevel.HUNDRED, IceLevel.NORMAL,
                        Collections.emptyList()).optionsHash());
    }

    @Test
    public void differentSugarChangesHash() {
        assertNotEquals(options(Size.S, SugarLevel.ZERO, IceLevel.NORMAL,
                        Collections.emptyList()).optionsHash(),
                options(Size.S, SugarLevel.FIFTY, IceLevel.NORMAL,
                        Collections.emptyList()).optionsHash());
    }

    @Test
    public void differentIceChangesHash() {
        assertNotEquals(options(Size.S, SugarLevel.HUNDRED, IceLevel.NONE,
                        Collections.emptyList()).optionsHash(),
                options(Size.S, SugarLevel.HUNDRED, IceLevel.MORE,
                        Collections.emptyList()).optionsHash());
    }

    @Test
    public void differentToppingsChangeHash() {
        List<Topping> noToppings = Collections.emptyList();
        List<Topping> pearls = Collections.singletonList(
                new Topping("pearls", "Trân châu", 7000));

        assertNotEquals(options(Size.S, SugarLevel.HUNDRED, IceLevel.NORMAL,
                        noToppings).optionsHash(),
                options(Size.S, SugarLevel.HUNDRED, IceLevel.NORMAL,
                        pearls).optionsHash());
    }

    private static SelectedOptions options(Size size, SugarLevel sugar,
                                           IceLevel ice, List<Topping> toppings) {
        return new SelectedOptions(size, sugar, ice, toppings, false, "");
    }
}
