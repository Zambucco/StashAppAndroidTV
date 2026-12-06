package com.github.damontecres.stashapp.suppliers

import com.apollographql.apollo.api.Optional
import com.apollographql.apollo.api.Query
import com.github.damontecres.stashapp.api.CountGroupRelationshipsQuery
import com.github.damontecres.stashapp.api.FindGroupRelationshipsQuery
import com.github.damontecres.stashapp.api.fragment.GroupData
import com.github.damontecres.stashapp.api.fragment.GroupDescriptionData
import com.github.damontecres.stashapp.api.fragment.GroupRelationshipData
import com.github.damontecres.stashapp.api.fragment.GroupRelationshipType
import com.github.damontecres.stashapp.api.type.CriterionModifier
import com.github.damontecres.stashapp.api.type.FindFilterType
import com.github.damontecres.stashapp.api.type.GroupFilterType
import com.github.damontecres.stashapp.api.type.HierarchicalMultiCriterionInput
import com.github.damontecres.stashapp.data.DataType

/**
 * Supplies the groups related to [groupId]
 *
 * @param depth the hierarchy depth: 1 = direct relationships only (default), -1 = all levels
 */
class GroupRelationshipDataSupplier(
    private val groupId: String,
    private val type: GroupRelationshipType,
    private val depth: Int = 1,
) : StashPagingSource.DataSupplier<FindGroupRelationshipsQuery.Data, GroupRelationshipData, CountGroupRelationshipsQuery.Data> {
    override val dataType: DataType get() = DataType.GROUP

    private val isDirectOnly: Boolean get() = depth == 1

    internal fun createGroupFilter(): GroupFilterType {
        val criterion =
            Optional.present(
                HierarchicalMultiCriterionInput(
                    value = Optional.present(listOf(groupId)),
                    modifier = CriterionModifier.INCLUDES,
                    depth = Optional.present(depth),
                ),
            )
        return when (type) {
            GroupRelationshipType.CONTAINING -> GroupFilterType(sub_groups = criterion)
            GroupRelationshipType.SUB -> GroupFilterType(containing_groups = criterion)
        }
    }

    override fun createQuery(filter: FindFilterType?): Query<FindGroupRelationshipsQuery.Data> =
        FindGroupRelationshipsQuery(
            filter = filter,
            group_filter = createGroupFilter(),
            ids = null,
        )

    override fun getDefaultFilter(): FindFilterType = DataType.GROUP.asDefaultFindFilterType

    /**
     * For direct relationships, the count is read from the group itself (`sub_group_count` / `containing_groups`).
     *
     * Those fields only cover direct relationships, so for any other depth the related groups are queried with the
     * same filter as [createQuery] (all pages, only ids are selected) and the number of results is used instead.
     * This keeps the pager size exact so nested results are not truncated.
     */
    override fun createCountQuery(filter: FindFilterType?): Query<CountGroupRelationshipsQuery.Data> =
        if (isDirectOnly) {
            CountGroupRelationshipsQuery(filter, null, listOf(groupId))
        } else {
            CountGroupRelationshipsQuery(
                filter = (filter ?: FindFilterType()).copy(page = Optional.present(1), per_page = Optional.present(-1)),
                group_filter = createGroupFilter(),
                ids = null,
            )
        }

    override fun parseCountQuery(data: CountGroupRelationshipsQuery.Data): Int =
        if (!isDirectOnly) {
            data.findGroups.groups.size
        } else {
            when (type) {
                GroupRelationshipType.SUB -> {
                    data.findGroups.groups
                        .firstOrNull()
                        ?.sub_group_count
                }

                GroupRelationshipType.CONTAINING -> {
                    data.findGroups.groups
                        .firstOrNull()
                        ?.containing_groups
                        ?.size
                }
            } ?: 0
        }

    override fun parseQuery(data: FindGroupRelationshipsQuery.Data): List<GroupRelationshipData> =
        data.findGroups.groups
            .mapNotNull { group ->
                val description =
                    when (type) {
                        GroupRelationshipType.CONTAINING -> {
                            group.sub_groups
                                .firstOrNull { it.groupDescriptionData.group.groupData.id == groupId }
                                ?.groupDescriptionData
                        }

                        GroupRelationshipType.SUB -> {
                            group.containing_groups
                                .firstOrNull { it.groupDescriptionData.group.groupData.id == groupId }
                                ?.groupDescriptionData
                        }
                    }
                if (description != null) {
                    toRelationship(group.groupData, description)
                } else if (!isDirectOnly) {
                    // Nested (non-direct) relationship, so there is no description relative to groupId
                    GroupRelationshipData(group.groupData, type, null)
                } else {
                    null
                }
            }

    private fun toRelationship(
        group: GroupData,
        groupDescriptionData: GroupDescriptionData,
    ): GroupRelationshipData =
        GroupRelationshipData(
            group,
            type,
            groupDescriptionData.description,
        )
}
