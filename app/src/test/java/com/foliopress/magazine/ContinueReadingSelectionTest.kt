package com.foliopress.magazine

import com.foliopress.magazine.model.Article
import com.foliopress.magazine.model.Issue
import com.foliopress.magazine.model.IssueType
import com.foliopress.magazine.ui.screens.selectLatestUnfinishedIssue
import org.junit.Assert.assertEquals
import org.junit.Test

class ContinueReadingSelectionTest {
    @Test
    fun selectsNewestStartedIssueThatIsNotFinished() {
        val olderInProgress = issue(number = "2", progress = 0.4f)
        val latestFinished = issue(number = "10", progress = 1f)
        val newestUnread = issue(number = "12", progress = 0f)

        assertEquals(
            olderInProgress.id,
            selectLatestUnfinishedIssue(listOf(olderInProgress, latestFinished, newestUnread))?.id
        )
    }

    @Test
    fun laterArticleKeepsIssueUnfinishedEvenWhenCurrentArticleIsComplete() {
        val issue = issue(number = "5", progress = 1f, articleCount = 2)

        assertEquals(issue.id, selectLatestUnfinishedIssue(listOf(issue))?.id)
    }

    private fun issue(
        number: String,
        progress: Float,
        articleCount: Int = 1
    ) = Issue(
        id = "issue-$number",
        number = number,
        type = IssueType.DIGITAL,
        title = "Issue $number",
        subtitle = "",
        date = "",
        articles = List(articleCount) { index ->
            Article(
                id = "article-$index",
                category = "",
                title = "Article $index",
                deck = "",
                author = "",
                date = ""
            )
        },
        lastReadProgress = progress
    )
}
