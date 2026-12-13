package com.roshanravan.mineralatlas

/**
 * Pure Kotlin (KMP-ready, zero Android imports) graph & tree traversal engine
 * for MineralAtlas v0.7.4 Interactive Knowledge Map Explorer.
 */

internal data class KnowledgeNode(
    val id: String,
    val parentId: String?,
    val depth: Int,
    val order: Int,
    val label: String,
    val shape: String,
    val dateRange: String?,
    val linkType: String?,
    val linkId: String?,
)

internal data class KnowledgeMap(
    val id: String,
    val slug: String,
    val title: String,
    val author: String,
    val repo: String,
    val url: String,
    val diagramType: String,
    val category: String,
    val summary: String,
    val licenseNote: String,
    val nodeCount: Int,
    val maxDepth: Int,
    val nodes: List<KnowledgeNode>,
) {
    val nodesById: Map<String, KnowledgeNode> = nodes.associateBy(KnowledgeNode::id)
    val childrenByParent: Map<String?, List<KnowledgeNode>> = nodes.groupBy(KnowledgeNode::parentId)
        .mapValues { (_, list) -> list.sortedBy(KnowledgeNode::order) }
    val rootNode: KnowledgeNode? = nodes.firstOrNull { it.parentId == null } ?: nodes.firstOrNull()
}

internal data class KnowledgeMapDataset(
    val author: String,
    val maps: List<KnowledgeMap>,
) {
    val mapsById: Map<String, KnowledgeMap> = maps.associateBy(KnowledgeMap::id)
}

internal data class CrossMapNodeHit(
    val map: KnowledgeMap,
    val node: KnowledgeNode,
)

internal object KnowledgeMapEngine {

    /**
     * Returns visible nodes in pre-order depth-first traversal honoring collapsed branches.
     */
    fun visibleOutlineNodes(
        map: KnowledgeMap,
        collapsedIds: Set<String>,
        searchQuery: String = "",
    ): List<KnowledgeNode> {
        val q = searchQuery.trim().lowercase()
        if (q.isNotEmpty()) {
            val matched = map.nodes.filter {
                it.label.lowercase().contains(q) || (it.dateRange?.lowercase()?.contains(q) == true)
            }
            // Include ancestors of matched nodes so hierarchy remains intelligible
            val keepIds = mutableSetOf<String>()
            for (m in matched) {
                var cur: KnowledgeNode? = m
                while (cur != null) {
                    keepIds += cur.id
                    cur = cur.parentId?.let { map.nodesById[it] }
                }
            }
            return traverse(map, emptySet()).filter { it.id in keepIds }
        }
        return traverse(map, collapsedIds)
    }

    private fun traverse(map: KnowledgeMap, collapsedIds: Set<String>): List<KnowledgeNode> {
        val out = mutableListOf<KnowledgeNode>()
        fun walk(parentId: String?) {
            val kids = map.childrenByParent[parentId].orEmpty()
            for (k in kids) {
                out += k
                if (k.id !in collapsedIds) {
                    walk(k.id)
                }
            }
        }
        walk(null)
        return out
    }

    fun breadcrumbPath(map: KnowledgeMap, nodeId: String): List<KnowledgeNode> {
        val path = mutableListOf<KnowledgeNode>()
        var cur = map.nodesById[nodeId]
        while (cur != null) {
            path += cur
            cur = cur.parentId?.let { map.nodesById[it] }
        }
        return path.reversed()
    }

    fun relatedNodes(map: KnowledgeMap, nodeId: String): List<KnowledgeNode> {
        val node = map.nodesById[nodeId] ?: return emptyList()
        val siblings = map.childrenByParent[node.parentId].orEmpty().filterNot { it.id == nodeId }
        val children = map.childrenByParent[nodeId].orEmpty()
        return (children + siblings).take(8)
    }

    fun searchAcrossMaps(dataset: KnowledgeMapDataset, query: String, limit: Int = 10): List<CrossMapNodeHit> {
        val q = query.trim().lowercase()
        if (q.length < 2) return emptyList()
        val hits = mutableListOf<CrossMapNodeHit>()
        for (map in dataset.maps) {
            for (node in map.nodes) {
                if (node.label.lowercase().contains(q)) {
                    hits += CrossMapNodeHit(map, node)
                    if (hits.size >= limit) return hits
                }
            }
        }
        return hits
    }
}
