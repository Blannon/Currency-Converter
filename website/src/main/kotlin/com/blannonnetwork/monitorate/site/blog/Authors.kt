package com.blannonnetwork.monitorate.site.blog

import com.blannonnetwork.monitorate.site.SiteProperties
import org.springframework.stereotype.Service
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor
import java.io.File

/**
 * A writer with a public profile page at /authors/<id>/. Google looks for who wrote an article and why they can
 * be trusted (experience, expertise), so a byline that links to a real bio helps in Search, Discover and News.
 */
data class Author(
    val id: String,
    val name: String,
    /** "Person" for a named writer, "Organization" for a team byline. */
    val type: String,
    val role: String,
    val bio: String,
    /** Profiles elsewhere that confirm who this is, such as LinkedIn or X. */
    val sameAs: List<String> = emptyList(),
    val image: String? = null,
) {
    val path get() = "authors/$id/"
    val person get() = type == "Person"
}

/** Writers live in content/authors.yml, editable in Pages CMS. A post's `author` matches a writer's name or id. */
@Service
class Authors(private val site: SiteProperties) {

    fun all(): List<Author> {
        val file = File(site.contentDir, "authors.yml")
        if (!file.isFile) return emptyList()
        val root = Yaml(SafeConstructor(LoaderOptions())).load<Any?>(file.readText()) as? Map<*, *> ?: return emptyList()
        val list = root["authors"] as? List<*> ?: return emptyList()
        return list.mapNotNull { it as? Map<*, *> }.map { m ->
            fun str(key: String) = m[key]?.toString()?.trim().orEmpty()
            val name = str("name").ifEmpty { error("authors.yml: an author has no name") }
            val id = str("id").ifEmpty { name }.lowercase().replace(Regex("[^a-z0-9]+"), "-").trim('-')
            Author(
                id = id,
                name = name,
                type = if (str("type").equals("organization", ignoreCase = true)) "Organization" else "Person",
                role = str("role"),
                bio = str("bio").ifEmpty { error("authors.yml: $name has no bio") },
                sameAs = (m["same_as"] as? List<*>).orEmpty().map { it.toString().trim() }.filter { it.startsWith("https://") },
                image = str("image").takeIf { it.startsWith("https://") },
            )
        }
    }

    /** The writer behind a post's byline, if they have a profile. */
    fun of(post: Post): Author? = all().firstOrNull { it.name == post.author || it.id == post.author }

    fun byId(id: String): Author? = all().firstOrNull { it.id == id }
}
