package com.coffeeshop.client.ui.auth;

public final class BirthDateValidator {
    private BirthDateValidator() { }
    public static boolean isAtLeastThirteen(int year,int month,int day,int todayYear,int todayMonth,int todayDay){
        if(year>todayYear || (year==todayYear && month>todayMonth) || (year==todayYear && month==todayMonth && day>todayDay)) return false;
        int age=todayYear-year;
        if(todayMonth<month || (todayMonth==month && todayDay<day)) age--;
        return age>=13;
    }
}
