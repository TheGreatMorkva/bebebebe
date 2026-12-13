package absolutelyaya.ultracraft.client.anim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Анимация игрока из player.animation.json (формат GeckoLib/Bedrock, тот же файл, что и в оригинале).
 * Содержит только каналы position и rotation, интерполяция линейная или "step".
 */
final class AnimData
{
	static final class Track
	{
		final float[] times;
		final float[][] vals;
		final boolean[] step;
		
		Track(float[] times, float[][] vals, boolean[] step)
		{
			this.times = times;
			this.vals = vals;
			this.step = step;
		}
		
		float[] sample(float sec)
		{
			int n = times.length;
			if(sec <= times[0])
				return vals[0];
			if(sec >= times[n - 1])
				return vals[n - 1];
			int i = 0;
			while(times[i + 1] <= sec) //sec < times[n - 1], выход за массив невозможен
				i++;
			if(step[i])
				return vals[i];
			float f = (sec - times[i]) / (times[i + 1] - times[i]);
			float[] a = vals[i], b = vals[i + 1];
			return new float[]{a[0] + (b[0] - a[0]) * f, a[1] + (b[1] - a[1]) * f, a[2] + (b[2] - a[2]) * f};
		}
	}
	
	static final class Bone
	{
		Track pos, rot;
	}
	
	final String name;
	final float length;
	final boolean loop;
	final Map<String, Bone> bones = new HashMap<>();
	
	AnimData(String name, float length, boolean loop)
	{
		this.name = name;
		this.length = length;
		this.loop = loop;
	}
	
	/** Порядок анимаций в файле = их числовые id (как в PlayerAnimator оригинала). */
	static List<AnimData> parse(JsonObject animations)
	{
		List<AnimData> list = new ArrayList<>();
		for(Map.Entry<String, JsonElement> e : animations.entrySet())
		{
			JsonObject a = e.getValue().getAsJsonObject();
			float length = a.has("animation_length") ? a.get("animation_length").getAsFloat() : 0f;
			boolean loop = false;
			if(a.has("loop") && a.get("loop").isJsonPrimitive())
			{
				if(a.get("loop").getAsJsonPrimitive().isBoolean())
					loop = a.get("loop").getAsBoolean();
				else
				{
					loop = true; //"hold_on_last_frame": держим последний кадр
					length = Math.max(length, 10000f);
				}
			}
			AnimData d = new AnimData(e.getKey(), length, loop);
			if(a.has("bones"))
				for(Map.Entry<String, JsonElement> be : a.getAsJsonObject("bones").entrySet())
				{
					if(be.getKey().endsWith("_bend"))
						continue;
					JsonObject bo = be.getValue().getAsJsonObject();
					Bone b = new Bone();
					b.pos = bo.has("position") ? readTrack(bo.get("position")) : null;
					b.rot = bo.has("rotation") ? readTrack(bo.get("rotation")) : null;
					d.bones.put(be.getKey(), b);
				}
			list.add(d);
		}
		return list;
	}
	
	static Track readTrack(JsonElement el)
	{
		TreeMap<Float, float[]> keys = new TreeMap<>();
		TreeMap<Float, Boolean> steps = new TreeMap<>();
		if(el.isJsonArray()) //одно значение без времени
		{
			keys.put(0f, vec(el.getAsJsonArray()));
			steps.put(0f, false);
		}
		else
			for(Map.Entry<String, JsonElement> e : el.getAsJsonObject().entrySet())
			{
				if(e.getKey().equals("vector") && e.getValue().isJsonArray())
				{
					keys.put(0f, vec(e.getValue().getAsJsonArray()));
					steps.put(0f, false);
					continue;
				}
				float t;
				try
				{
					t = Float.parseFloat(e.getKey());
				}
				catch(NumberFormatException ex)
				{
					continue; //служебное поле (например "easing")
				}
				JsonElement v = e.getValue();
				boolean step = false;
				JsonArray arr;
				if(v.isJsonArray())
					arr = v.getAsJsonArray();
				else
				{
					JsonObject o = v.getAsJsonObject();
					if(o.has("vector"))
						arr = o.get("vector").getAsJsonArray();
					else if(o.has("post"))
						arr = vecEl(o.get("post"));
					else if(o.has("pre"))
						arr = vecEl(o.get("pre"));
					else
						continue;
					if(o.has("easing") && o.get("easing").isJsonPrimitive())
						step = "step".equals(o.get("easing").getAsString()) || "constant".equals(o.get("easing").getAsString());
				}
				keys.put(t, vec(arr));
				steps.put(t, step);
			}
		if(keys.isEmpty())
			return null;
		int n = keys.size(), i = 0;
		float[] times = new float[n];
		float[][] vals = new float[n][];
		boolean[] step = new boolean[n];
		for(Map.Entry<Float, float[]> e : keys.entrySet())
		{
			times[i] = e.getKey();
			vals[i] = e.getValue();
			step[i] = steps.get(e.getKey());
			i++;
		}
		return new Track(times, vals, step);
	}
	
	static JsonArray vecEl(JsonElement e)
	{
		return e.isJsonArray() ? e.getAsJsonArray() : e.getAsJsonObject().get("vector").getAsJsonArray();
	}
	
	static float[] vec(JsonArray a)
	{
		return new float[]{a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()};
	}
}
