package absolutelyaya.ultracraft.client;

import absolutelyaya.ultracraft.Ultracraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.resources.IResource;
import net.minecraft.client.resources.IResourceManager;
import net.minecraft.client.resources.IResourceManagerReloadListener;
import net.minecraft.client.resources.Locale;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.translation.LanguageMap;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Страховка для переводов: после каждой перезагрузки ресурсов сам читает assets/ultracraft/lang/*.lang
 * и добавляет строки и в LanguageMap (названия предметов, сообщения), и в клиентский Locale (клавиши, вкладка).
 * В лог пишется результат, чтобы было видно, нашлись ли файлы переводов.
 */
public class LangFix implements IResourceManagerReloadListener
{
	static final Logger LOG = LogManager.getLogger("ultracraft");
	
	@Override
	public void onResourceManagerReload(IResourceManager rm)
	{
		List<String> codes = new ArrayList<>();
		codes.add("en_us");
		String cur = Minecraft.getMinecraft().getLanguageManager().getCurrentLanguage().getLanguageCode();
		if(!"en_us".equals(cur))
			codes.add(cur);
		Map<String, String> merged = new HashMap<>();
		for(String code : codes)
		{
			int files = 0;
			try
			{
				for(IResource r : rm.getAllResources(new ResourceLocation(Ultracraft.MODID, "lang/" + code + ".lang")))
				{
					files++;
					try(InputStream in = r.getInputStream())
					{
						merged.putAll(LanguageMap.parseLangFile(in));
					}
				}
			}
			catch(IOException ignored) {}
			LOG.info("Ultracraft lang '{}': files found = {}", code, files);
		}
		if(merged.isEmpty())
		{
			LOG.warn("Ultracraft: no translations found in assets/{}/lang", Ultracraft.MODID);
			return;
		}
		//LanguageMap: названия предметов, TextComponentTranslation
		StringBuilder sb = new StringBuilder();
		for(Map.Entry<String, String> e : merged.entrySet())
			sb.append(e.getKey()).append('=').append(e.getValue()).append('\n');
		LanguageMap.inject(new ByteArrayInputStream(sb.toString().getBytes(StandardCharsets.UTF_8)));
		//клиентский Locale: названия клавиш и вкладки творческого режима
		try
		{
			Locale locale = ObfuscationReflectionHelper.getPrivateValue(I18n.class, null, "i18nLocale", "field_135054_a");
			Map<String, String> props = ObfuscationReflectionHelper.getPrivateValue(Locale.class, locale, "properties", "field_135032_a");
			props.putAll(merged);
		}
		catch(Exception ex)
		{
			LOG.warn("Ultracraft: could not inject translations into client Locale", ex);
		}
		LOG.info("Ultracraft: {} translation keys loaded", merged.size());
	}
}
