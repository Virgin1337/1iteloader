package dev.liteloader.loader.resource;

import net.minecraft.resource.Resource;
import net.minecraft.util.Identifier;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

public final class RuntimeResourceBridge {
    private RuntimeResourceBridge() {
    }

    public static Optional<Resource> interceptGetResource(Identifier id) {
        if (id == null) {
            return null;
        }

        byte[] data = RuntimeResourceLoader.getResource(resolveAssetPath(id));
        if (data == null) {
            return null;
        }

        Resource resource = RuntimeMemoryResource.create(data);
        return resource == null ? null : Optional.of(resource);
    }

    public static Map<Identifier, Resource> interceptFindResources(String startingPath, Predicate<Identifier> allowedPathPredicate) {
        if (!RuntimeResourceLoader.ensureInitialized()) {
            return null;
        }

        Map<Identifier, Resource> resources = new LinkedHashMap<>();
        for (String entry : RuntimeResourceLoader.getResourcePaths()) {
            Identifier id = toFindResourceId(entry, startingPath);
            if (id == null) {
                continue;
            }
            if (allowedPathPredicate != null && !allowedPathPredicate.test(id)) {
                continue;
            }

            Resource resource = RuntimeMemoryResource.create(RuntimeResourceLoader.getResource(entry));
            if (resource != null) {
                resources.put(id, resource);
            }
        }

        return resources.isEmpty() ? null : resources;
    }

    public static Map<Identifier, List<Resource>> interceptFindAllResources(String startingPath, Predicate<Identifier> allowedPathPredicate) {
        Map<Identifier, Resource> single = interceptFindResources(startingPath, allowedPathPredicate);
        if (single == null) {
            return null;
        }

        Map<Identifier, List<Resource>> resources = new LinkedHashMap<>();
        for (Map.Entry<Identifier, Resource> entry : single.entrySet()) {
            resources.put(entry.getKey(), List.of(entry.getValue()));
        }
        return resources;
    }

    public static Set<String> interceptNamespaces(Set<String> namespaces) {
        namespaces.addAll(RuntimeResourceLoader.getNamespaces());
        return namespaces;
    }

    private static String resolveAssetPath(Identifier id) {
        String directPath = "assets/" + id.getNamespace() + "/" + id.getPath();
        if (RuntimeResourceLoader.hasResource(directPath)) {
            return directPath;
        }

        String shaderPath = "assets/" + id.getNamespace() + "/shaders/" + id.getPath();
        if (RuntimeResourceLoader.hasResource(shaderPath)) {
            return shaderPath;
        }

        String postEffectPath = "assets/" + id.getNamespace() + "/post_effect/" + id.getPath();
        if (RuntimeResourceLoader.hasResource(postEffectPath)) {
            return postEffectPath;
        }

        return directPath;
    }

    private static Identifier toFindResourceId(String assetPath, String startingPath) {
        if (!assetPath.startsWith("assets/")) {
            return null;
        }

        String[] parts = assetPath.split("/", 4);
        if (parts.length < 4) {
            return null;
        }

        String namespace = parts[1];
        String path = parts[2] + "/" + parts[3];
        if (!path.startsWith(startingPath + "/")) {
            return null;
        }

        return Identifier.of(namespace, path);
    }
}
