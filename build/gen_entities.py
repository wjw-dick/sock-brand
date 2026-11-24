# -*- coding: utf-8 -*-
"""从 V1__schema.sql 生成 MyBatis-Plus 实体与 Mapper（一次性脚手架工具）。"""
import os
import re

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SCHEMA = os.path.join(ROOT, "backend", "src", "main", "resources", "db", "migration", "V1__schema.sql")
JAVA = os.path.join(ROOT, "backend", "src", "main", "java", "com", "sockbrand")

MODULE_BY_PREFIX = {
    "platform_": "platform",
    "sys_": "system",
    "pd_": "product",
    "inv_": "inventory",
    "ord_": "order",
    "ful_": "fulfill",
    "dist_": "distribution",
    "sup_": "supply",
    "mem_": "member",
    "mkt_": "member",
    "cms_": "cms",
    "mp_": "mp",
}

ENC_COLUMNS = {
    "phone", "receiver_phone", "receiver_address", "app_secret", "token", "aes_key",
    "client_secret", "contact_phone", "config_json",
}


def camel(name, upper_first=False):
    parts = name.split("_")
    if upper_first:
        return "".join(p[:1].upper() + p[1:] for p in parts)
    return parts[0] + "".join(p[:1].upper() + p[1:] for p in parts[1:])


def class_name(table):
    if table.startswith("platform_"):
        return camel(table, True)
    return camel(table, True)


def type_of(sql_type):
    t = sql_type.upper()
    if "BIGINT" in t:
        return "Long"
    if "TINYINT" in t or re.match(r"^INT", t) or " INTEGER" in t:
        return "Integer"
    if "DECIMAL" in t or "NUMERIC" in t:
        return "java.math.BigDecimal"
    if "DATETIME" in t or "TIMESTAMP" in t:
        return "java.time.LocalDateTime"
    if t.startswith("DATE"):
        return "java.time.LocalDate"
    return "String"


def parse():
    sql = open(SCHEMA, encoding="utf-8").read()
    tables = {}
    for m in re.finditer(r"CREATE TABLE IF NOT EXISTS (\w+) \((.*?)\n\);", sql, re.S):
        table, body = m.group(1), m.group(2)
        cols = []
        for line in body.splitlines():
            line = line.strip().rstrip(",")
            if not line or line.upper().startswith("CONSTRAINT") or line.upper().startswith("PRIMARY KEY"):
                continue
            cm = re.match(r"^(\w+)\s+(.+)$", line)
            if not cm:
                continue
            name, rest = cm.group(1), cm.group(2)
            if name.lower() == "id":
                continue
            cols.append((name, type_of(rest)))
        tables[table] = cols
    return tables


def main():
    tables = parse()
    count = 0
    for table, cols in tables.items():
        module = None
        for prefix, mod in MODULE_BY_PREFIX.items():
            if table.startswith(prefix):
                module = mod
                break
        if module is None:
            print("SKIP", table)
            continue
        cls = class_name(table)
        platform = table.startswith("platform_")
        base = "PlatformBaseEntity" if platform else "BaseEntity"
        base_pkg = "com.sockbrand.common.entity." + base
        imports = set()
        for name, jtype in cols:
            if name in ("created_at", "updated_at", "deleted"):
                continue
            if name == "tenant_id" and not platform:
                continue
            imports.add(jtype)
            if name in ENC_COLUMNS:
                imports.add("com.sockbrand.common.crypto.EncryptedStringTypeHandler")

        pkg_dir = os.path.join(JAVA, "modules", module, "entity")
        mapper_dir = os.path.join(JAVA, "modules", module, "mapper")
        os.makedirs(pkg_dir, exist_ok=True)
        os.makedirs(mapper_dir, exist_ok=True)

        lines = []
        lines.append("package com.sockbrand.modules.%s.entity;" % module)
        lines.append("")
        lines.append("import com.baomidou.mybatisplus.annotation.TableName;")
        if any(name in ENC_COLUMNS for name, _ in cols):
            lines.append("import com.baomidou.mybatisplus.annotation.TableField;")
            lines.append("import com.sockbrand.common.crypto.EncryptedStringTypeHandler;")
        lines.append("import %s;" % base_pkg)
        lines.append("import lombok.Data;")
        lines.append("import lombok.EqualsAndHashCode;")
        plain_imports = sorted(t for t in imports if t.startswith("java."))
        for imp in plain_imports:
            lines.append("import %s;" % imp)
        lines.append("")
        lines.append("@Data")
        lines.append("@EqualsAndHashCode(callSuper = true)")
        if any(name in ENC_COLUMNS for name, _ in cols):
            lines.append('@TableName(value = "%s", autoResultMap = true)' % table)
        else:
            lines.append('@TableName("%s")' % table)
        lines.append("public class %s extends %s {" % (cls, base))
        for name, jtype in cols:
            if name in ("created_at", "updated_at", "deleted"):
                continue
            if name == "tenant_id" and not platform:
                continue
            field = camel(name)
            if name in ENC_COLUMNS:
                lines.append("    @TableField(typeHandler = EncryptedStringTypeHandler.class)")
            lines.append("    private %s %s;" % (jtype, field))
        lines.append("}")
        lines.append("")
        with open(os.path.join(pkg_dir, cls + ".java"), "w", encoding="utf-8") as f:
            f.write("\n".join(lines))

        mapper = cls + "Mapper"
        mapper_src = """package com.sockbrand.modules.%s.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.sockbrand.modules.%s.entity.%s;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface %s extends BaseMapper<%s> {
}
""" % (module, module, cls, mapper, cls)
        with open(os.path.join(mapper_dir, mapper + ".java"), "w", encoding="utf-8") as f:
            f.write(mapper_src)
        count += 1
    print("generated entities:", count)


if __name__ == "__main__":
    main()
