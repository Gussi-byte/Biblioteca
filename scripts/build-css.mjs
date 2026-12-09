import { bundleAsync } from "lightningcss";
import { mkdir, readFile, stat, writeFile } from "node:fs/promises";
import path from "node:path";
import { fileURLToPath } from "node:url";

const projectRoot = path.resolve(fileURLToPath(new URL("..", import.meta.url)));
const cssRoot = path.join(
  projectRoot,
  "src",
  "main",
  "resources",
  "static",
  "css",
);
const staticRoot = path.dirname(cssRoot);

const entries = [
  {
    name: "criar-biblioteca",
    input: path.join(cssRoot, "entries", "criar-biblioteca.css"),
    output: path.join(cssRoot, "bundles", "criar-biblioteca.min.css"),
  },
  {
    name: "suporte",
    input: path.join(cssRoot, "entries", "suporte.css"),
    output: path.join(cssRoot, "bundles", "suporte.min.css"),
  },
  {
    name: "relatorios-portal",
    input: path.join(cssRoot, "entries", "relatorios-portal.css"),
    output: path.join(cssRoot, "bundles", "relatorios-portal.min.css"),
  },
  {
    name: "header",
    input: path.join(cssRoot, "entries", "header.css"),
    output: path.join(cssRoot, "bundles", "header.min.css"),
  },
  {
    name: "sidebar",
    input: path.join(cssRoot, "entries", "sidebar.css"),
    output: path.join(cssRoot, "bundles", "sidebar.min.css"),
  },
  {
    name: "portal",
    input: path.join(cssRoot, "entries", "portal.css"),
    output: path.join(cssRoot, "bundles", "portal.min.css"),
  },
  {
    name: "usuarios",
    input: path.join(cssRoot, "entries", "usuarios.css"),
    output: path.join(cssRoot, "bundles", "usuarios.min.css"),
  },
  {
    name: "galeria",
    input: path.join(cssRoot, "entries", "galeria.css"),
    output: path.join(cssRoot, "bundles", "galeria.min.css"),
  },
  {
    name: "emprestimos",
    input: path.join(cssRoot, "entries", "emprestimos.css"),
    output: path.join(cssRoot, "bundles", "emprestimos.min.css"),
  },
  {
    name: "repositorio",
    input: path.join(cssRoot, "entries", "repositorio.css"),
    output: path.join(cssRoot, "bundles", "repositorio.min.css"),
  },
  {
    name: "acervo",
    input: path.join(cssRoot, "entries", "acervo.css"),
    output: path.join(cssRoot, "bundles", "acervo.min.css"),
  },
  {
    name: "estante",
    input: path.join(cssRoot, "entries", "estante.css"),
    output: path.join(cssRoot, "bundles", "estante.min.css"),
  },
  {
    name: "login",
    input: path.join(cssRoot, "entries", "login.css"),
    output: path.join(cssRoot, "bundles", "login.min.css"),
  },
  {
    name: "cadastro",
    input: path.join(cssRoot, "entries", "cadastro.css"),
    output: path.join(cssRoot, "bundles", "cadastro.min.css"),
  },
  {
    name: "index",
    input: path.join(cssRoot, "entries", "index.css"),
    output: path.join(cssRoot, "bundles", "index.min.css"),
  },
  {
    name: "perfil",
    input: path.join(cssRoot, "entries", "perfil.css"),
    output: path.join(cssRoot, "bundles", "perfil.min.css"),
  },
];

const checkOnly = process.argv.includes("--check");

async function compile(entry) {
  const result = await bundleAsync({
    filename: entry.input,
    cssModules: false,
    minify: true,
    projectRoot,
    resolver: {
      resolve(specifier, originatingFile) {
        if (/^https?:\/\//i.test(specifier)) {
          return { external: specifier };
        }

        return path.resolve(path.dirname(originatingFile), specifier);
      },
    },
  });

  if (result.warnings.length > 0) {
    const details = result.warnings
      .map((warning) => warning.message ?? String(warning))
      .join("\n");
    throw new Error(`Avisos ao compilar ${entry.name}:\n${details}`);
  }

  return Buffer.concat([Buffer.from(result.code), Buffer.from("\n")]);
}

async function check(entry, expected) {
  let current;

  try {
    current = await readFile(entry.output);
  } catch (error) {
    if (error?.code === "ENOENT") {
      throw new Error(
        `Bundle ausente: ${path.relative(projectRoot, entry.output)}. ` +
          "Execute npm run build:css.",
      );
    }
    throw error;
  }

  if (!current.equals(expected)) {
    throw new Error(
      `Bundle desatualizado: ${path.relative(projectRoot, entry.output)}. ` +
        "Execute npm run build:css.",
    );
  }
}

async function validateLocalUrls(entry, compiled) {
  const content = compiled.toString("utf8");
  const urls = content.matchAll(
    /url\(\s*(?:"([^"]+)"|'([^']+)'|([^\s)]+))\s*\)/g,
  );

  for (const match of urls) {
    const reference = match[1] ?? match[2] ?? match[3];

    if (
      !reference ||
      /^(?:data:|https?:|\/\/|#)/i.test(reference) ||
      reference.includes("var(")
    ) {
      continue;
    }

    const withoutSuffix = reference.split(/[?#]/, 1)[0];
    const decoded = decodeURIComponent(withoutSuffix);
    const resource = decoded.startsWith("/")
      ? path.resolve(staticRoot, `.${decoded}`)
      : path.resolve(path.dirname(entry.output), decoded);

    try {
      const details = await stat(resource);
      if (!details.isFile()) {
        throw new Error("o destino nao e um arquivo");
      }
    } catch {
      throw new Error(
        `Recurso CSS ausente em ${entry.name}: ${reference} ` +
          `(resolvido como ${path.relative(projectRoot, resource)})`,
      );
    }
  }
}

async function main() {
  if (!checkOnly) {
    await mkdir(path.join(cssRoot, "bundles"), { recursive: true });
  }

  for (const entry of entries) {
    const compiled = await compile(entry);
    await validateLocalUrls(entry, compiled);

    if (checkOnly) {
      await check(entry, compiled);
      console.log(`CSS verificado: ${entry.name}`);
      continue;
    }

    await writeFile(entry.output, compiled);
    console.log(
      `CSS gerado: ${path.relative(projectRoot, entry.output)} (${compiled.length} bytes)`,
    );
  }
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
