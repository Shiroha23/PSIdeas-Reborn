package io.github.shiroha23.rpsideas.datagen;

import io.github.shiroha23.rpsideas.RPSIdeas;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.LanguageProvider;

public final class ModLanguageProvider extends LanguageProvider {

    private final String locale;

    public ModLanguageProvider(PackOutput output, String locale) {
        super(output, RPSIdeas.MOD_ID, locale);
        this.locale = locale;
    }

    @Override
    protected void addTranslations() {
        boolean zh = locale.equals("zh_cn");
        add("itemGroup." + RPSIdeas.MOD_ID, zh ? "随机 PSI 点子" : "Random PSIdeas");
    }
}
