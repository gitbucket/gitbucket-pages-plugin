package gitbucket.plugin.pages

import gitbucket.core.plugin.AccountHookV2
import gitbucket.plugin.model.Profile.profile.blockingApi._
import gitbucket.plugin.service.PagesService

class PagesAccountHook extends PagesAccountHookBase with PagesService

trait PagesAccountHookBase extends AccountHookV2 {
  self: PagesService =>

  // PAGES has no foreign key to ACCOUNT, so the page options of the account's repositories are updated here
  override def renamed(accountId: Long, oldUserName: String, newUserName: String)(implicit session: Session): Unit =
    renameOwner(oldUserName, newUserName)
}
