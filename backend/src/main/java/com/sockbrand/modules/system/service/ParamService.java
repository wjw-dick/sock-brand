package com.sockbrand.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.sockbrand.modules.system.entity.SysParam;
import com.sockbrand.modules.system.mapper.SysParamMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class ParamService {

    private final SysParamMapper paramMapper;
    private final Map<String, String> cache = new ConcurrentHashMap<>();

    public String get(String key, String def) {
        String cached = cache.get(key);
        if (cached != null) {
            return cached;
        }
        SysParam param = paramMapper.selectOne(new LambdaQueryWrapper<SysParam>()
                .eq(SysParam::getParamKey, key).last("limit 1"));
        String value = param == null || param.getParamValue() == null ? def : param.getParamValue();
        if (value != null) {
            cache.put(key, value);
        }
        return value;
    }

    public int getInt(String key, int def) {
        try {
            return Integer.parseInt(get(key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    public BigDecimal getDecimal(String key, BigDecimal def) {
        try {
            return new BigDecimal(get(key, def.toPlainString()));
        } catch (RuntimeException e) {
            return def;
        }
    }

    public boolean getBool(String key, boolean def) {
        return Boolean.parseBoolean(get(key, String.valueOf(def)));
    }

    public List<SysParam> all() {
        return paramMapper.selectList(null);
    }

    public void invalidate() {
        cache.clear();
    }
}
