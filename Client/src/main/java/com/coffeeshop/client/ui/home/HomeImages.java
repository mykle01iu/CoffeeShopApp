package com.coffeeshop.client.ui.home;

import android.content.Context;
import android.content.res.Resources;

import com.coffeeshop.client.R;
import com.coffeeshop.client.catalog.model.Product;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Tìm ảnh theo slot đặt tên quy ước (img_home_banner_*, img_home_event_*, ...) không cần sửa code khi thêm/bớt file. */
public final class HomeImages {
    private static final Map<String, Integer> DRINK_DRAWABLE_BY_NAME = new HashMap<>();

    static {
        DRINK_DRAWABLE_BY_NAME.put("thang", R.drawable.mm_thang);
        DRINK_DRAWABLE_BY_NAME.put("truffle", R.drawable.mm_truffle);
        DRINK_DRAWABLE_BY_NAME.put("nau truffle", R.drawable.mm_nau_truffle);
        DRINK_DRAWABLE_BY_NAME.put("nau", R.drawable.mm_nau);
        DRINK_DRAWABLE_BY_NAME.put("den", R.drawable.mm_den);
        DRINK_DRAWABLE_BY_NAME.put("cappu / latte", R.drawable.mm_cappu_latte);
        DRINK_DRAWABLE_BY_NAME.put("ame / espresso", R.drawable.mm_ame_espresso);
        DRINK_DRAWABLE_BY_NAME.put("lan", R.drawable.mm_lan);
        DRINK_DRAWABLE_BY_NAME.put("da lat", R.drawable.mm_da_lat);
        DRINK_DRAWABLE_BY_NAME.put("o long sua", R.drawable.mm_o_long_sua);
        DRINK_DRAWABLE_BY_NAME.put("o long nhai sua", R.drawable.mm_o_long_nhai_sua);
        DRINK_DRAWABLE_BY_NAME.put("phong lan", R.drawable.mm_phong_lan);
        DRINK_DRAWABLE_BY_NAME.put("phan xi pang", R.drawable.mm_phan_xi_pang);
        DRINK_DRAWABLE_BY_NAME.put("phu van", R.drawable.mm_phu_van);
        DRINK_DRAWABLE_BY_NAME.put("tam", R.drawable.mm_tam);
        DRINK_DRAWABLE_BY_NAME.put("khoi b'lao", R.drawable.mm_khoi_blao);
        DRINK_DRAWABLE_BY_NAME.put("khoi blao", R.drawable.mm_khoi_blao);
        DRINK_DRAWABLE_BY_NAME.put("tra vo ca phe", R.drawable.mm_tra_vo_ca_phe);
        DRINK_DRAWABLE_BY_NAME.put("o long dao do", R.drawable.mm_o_long_dao_do);
        DRINK_DRAWABLE_BY_NAME.put("gam", R.drawable.mm_gam);
        DRINK_DRAWABLE_BY_NAME.put("san may", R.drawable.mm_san_may);
        DRINK_DRAWABLE_BY_NAME.put("matcha coco latte", R.drawable.mm_matcha_coco_latte);
        DRINK_DRAWABLE_BY_NAME.put("si mo", R.drawable.mm_si_mo);
        DRINK_DRAWABLE_BY_NAME.put("lang biang", R.drawable.mm_lang_biang);
        DRINK_DRAWABLE_BY_NAME.put("o long nhiet doi", R.drawable.mm_o_long_nhiet_doi);
        DRINK_DRAWABLE_BY_NAME.put("bong", R.drawable.mm_bong);
    }

    private HomeImages() { }

    public static int getHeaderDrawable(Context context) {
        return context.getResources().getIdentifier("img_home_header", "drawable", context.getPackageName());
    }

    public static List<Integer> getBanners(Context context) {
        List<Integer> list = findNumbered(context, "img_home_banner_");
        if (list.isEmpty()) list.add(R.drawable.img_home_banner_1);
        return list;
    }

    public static List<Integer> getEvents(Context context) {
        List<Integer> list = findNumbered(context, "img_home_event_");
        if (list.isEmpty()) list.add(R.drawable.img_home_event_1);
        return list;
    }

    public static List<Integer> getNews(Context context) {
        List<Integer> list = findNumbered(context, "img_home_news_");
        if (list.isEmpty()) list.add(R.drawable.img_home_news_1);
        return list;
    }

    public static List<Integer> getPopupImages(Context context) {
        List<Integer> list = findNumbered(context, "popup_home_");
        if (list.isEmpty()) list.add(R.drawable.bg_splash);
        return list;
    }

    public static int resolveDrinkDrawable(Context context, Product product) {
        if (product == null) return R.color.mm_home_placeholder;
        if (product.imageRes != 0 && product.imageRes != R.drawable.logo_moc_mien_icon) {
            return product.imageRes;
        }
        String norm = normalize(product.name);
        Integer mapped = DRINK_DRAWABLE_BY_NAME.get(norm);
        if (mapped != null) return mapped;
        String slug = norm.replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
        if (!slug.isEmpty()) {
            Resources res = context.getResources();
            String pkg = context.getPackageName();
            int id = res.getIdentifier("img_drink_" + slug, "drawable", pkg);
            if (id != 0) return id;
            id = res.getIdentifier("mm_" + slug, "drawable", pkg);
            if (id != 0) return id;
        }
        return R.color.mm_home_placeholder;
    }

    private static List<Integer> findNumbered(Context context, String prefix) {
        Resources res = context.getResources();
        String pkg = context.getPackageName();
        List<Integer> result = new ArrayList<>();
        for (int i = 1; i <= 20; i++) {
            int id = res.getIdentifier(prefix + i, "drawable", pkg);
            if (id == 0) break;
            result.add(id);
        }
        return result;
    }

    public static String normalize(String value) {
        if (value == null) return "";
        String decomposed = Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('’', '\'')
                .replaceAll("\\s+", " ")
                .trim();
    }
}
