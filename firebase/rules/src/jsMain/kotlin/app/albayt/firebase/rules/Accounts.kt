@file:OptIn(ExperimentalJsExport::class)

package app.albayt.firebase.rules

import app.albayt.core.live.AccountNumber
import app.albayt.core.live.HouseAsk
import app.albayt.core.live.browsesAccounts
import app.albayt.core.live.findsAPerson
import app.albayt.core.live.seesEmails
import app.albayt.core.live.seesFullNames
import app.albayt.core.live.deleteRefusal as ruleOfDeleting
import app.albayt.core.live.houseRefusal as ruleOfTheHouse
import app.albayt.core.live.nameAsKept as ruleOfKeptNames
import app.albayt.core.live.nameRefusal as ruleOfNames
import app.albayt.core.live.pictureRefusal as ruleOfPictures

// What an account may be made of, what its person may ask of it, and who may ask what of the owner's page.

/** [houseRefusal][ruleOfTheHouse] by the names of [HouseAsk]: the refusal's name, or null when it is allowed. */
@JsExport
fun houseRefusal(byRole: String, ask: String): String? = ruleOfTheHouse(role(byRole), HouseAsk.valueOf(ask))?.name

@JsExport
fun nameRefusal(name: String): String? = ruleOfNames(name)?.name

@JsExport
fun nameAsKept(name: String): String = ruleOfKeptNames(name)

@JsExport
fun pictureRefusal(picture: Int?): String? = ruleOfPictures(picture)?.name

@JsExport
fun deleteRefusal(role: String): String? = ruleOfDeleting(role(role))?.name

/** Eight digits, the first not a zero. */
@JsExport
fun numberWellFormed(digits: String): Boolean = AccountNumber(digits).wellFormed

@JsExport
fun holdsARole(role: String): Boolean = role(role).holdsARole

@JsExport
fun isOwner(role: String): Boolean = role(role).isOwner

@JsExport
fun browsesAccounts(role: String): Boolean = role(role).browsesAccounts

@JsExport
fun findsAPerson(role: String): Boolean = role(role).findsAPerson

@JsExport
fun seesFullNames(role: String): Boolean = role(role).seesFullNames

@JsExport
fun seesEmails(role: String): Boolean = role(role).seesEmails

/** May read and answer the requests to become a reciter: whoever gives the reciter's role (ADR 0054). */
@JsExport
fun answersRequests(role: String): Boolean = role(role).givesTheRecitersRole
