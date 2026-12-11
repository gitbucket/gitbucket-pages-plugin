import gitbucket.core.GitBucketCoreModule
import gitbucket.core.plugin.{AccountHookV2, PluginRegistry}
import gitbucket.core.service.AccountService
import gitbucket.core.util.{DatabaseConfig, FileUtil}
import gitbucket.plugin.model.{Page, PageSourceType}
import gitbucket.plugin.model.Profile._
import gitbucket.plugin.model.Profile.profile.blockingApi._
import io.github.gitbucket.solidbase.Solidbase
import io.github.gitbucket.solidbase.model.Module
import liquibase.database.core.H2Database
import liquibase.database.jvm.JdbcConnection
import org.apache.commons.io.FileUtils
import org.scalatest.funsuite.AnyFunSuite

import java.io.File
import java.sql.DriverManager
import scala.util.{Random, Using}

class AccountRenameSpec extends AnyFunSuite {

  private val plugin = new Plugin()

  // Like GitBucket does when it loads the plugin
  plugin.accountHooks.foreach(PluginRegistry().addAccountHook)

  /** A new H2 database with GitBucket's tables and the plugin's tables. */
  private def withTestDB[A](action: Session => A): A =
    FileUtil.withTmpDir(new File(FileUtils.getTempDirectory, Random.alphanumeric.take(10).mkString)) { dir =>
      val (url, user, pass) = (DatabaseConfig.url(Some(dir.toString)), DatabaseConfig.user, DatabaseConfig.password)
      org.h2.Driver.load()
      Using.resource(DriverManager.getConnection(url, user, pass)) { conn =>
        val db = new H2Database()
        db.setConnection(new JdbcConnection(conn))
        val classLoader = Thread.currentThread.getContextClassLoader
        new Solidbase().migrate(conn, classLoader, db, GitBucketCoreModule)
        new Solidbase().migrate(conn, classLoader, db, new Module(plugin.pluginId, plugin.versions: _*))
      }
      Database.forURL(url, user, pass).withSession(action)
    }

  private def createAccount(userName: String)(implicit s: Session): Unit =
    AccountService.createAccount(userName, userName, userName, s"$userName@example.com", false, None, None)

  test("all account hooks of the plugin support renaming accounts") {
    assert(plugin.accountHooks.nonEmpty)
    assert(plugin.accountHooks.forall(_.isInstanceOf[AccountHookV2]))
  }

  test("renaming an account keeps the page options of its repositories") {
    withTestDB { implicit session =>
      createAccount("alice")
      createAccount("alicex")
      Pages.insertAll(
        Page("alice", "site", PageSourceType.MASTER_DOCS),
        Page("alice", "blog", PageSourceType.NONE),
        Page("alicex", "site", PageSourceType.MASTER)
      )

      AccountService.renameAccount("alice", "alice2")

      assert(
        Pages.list.toSet == Set(
          Page("alice2", "site", PageSourceType.MASTER_DOCS),
          Page("alice2", "blog", PageSourceType.NONE),
          Page("alicex", "site", PageSourceType.MASTER)
        )
      )
    }
  }
}
