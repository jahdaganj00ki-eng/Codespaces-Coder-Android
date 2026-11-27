package com.codespacescoder.android.ui.navigation

object Destinations {
    const val LOGIN = "login"
    const val REPOS = "repos"
    const val CODESPACES = "codespaces"
    const val EDITOR = "editor"
    const val SETTINGS = "settings"

    const val ARG_OWNER = "owner"
    const val ARG_REPO = "repo"
    const val ARG_NAME = "name"

    fun codespaces(owner: String, repo: String) = "$CODESPACES?$ARG_OWNER=$owner&$ARG_REPO=$repo"
    fun editor(owner: String, repo: String, name: String) =
        "$EDITOR?$ARG_OWNER=$owner&$ARG_REPO=$repo&$ARG_NAME=$name"
}