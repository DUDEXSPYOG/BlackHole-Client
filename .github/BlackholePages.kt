package com.movtery.zalithlauncher.ui.screens.content

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movtery.zalithlauncher.R
import com.movtery.zalithlauncher.game.account.Account
import com.movtery.zalithlauncher.game.account.AccountsManager
import com.movtery.zalithlauncher.game.account.getAccountTypeName
import com.movtery.zalithlauncher.game.account.isLocalAccount
import com.movtery.zalithlauncher.game.account.isSkinChangeAllowed
import com.movtery.zalithlauncher.game.version.installed.Version
import com.movtery.zalithlauncher.ui.screens.content.elements.PlayerFace

/** Replaces the old version list screen with the version popup */
@Composable
fun BlackholeVersionsScreen(onSettings: (Version) -> Unit, onClose: () -> Unit) {
    Image(
        painter = painterResource(R.drawable.bh_home),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize()
    )
    BlackholeInstallDialog()
    BlackholeVersionDialog(onSettings = onSettings, onClose = onClose)
}

/** Replaces the old account list. The login dialogs of the launcher stay as they are. */
@Composable
fun BlackholeAccountList(
    accounts: List<Account>,
    current: Account?,
    onAdd: () -> Unit,
    onSkin: (Account) -> Unit,
    onRefresh: (Account) -> Unit,
    onCopyUuid: (Account) -> Unit,
    onDelete: (Account) -> Unit
) {
    Box(Modifier.fillMaxSize().background(Color(0xFF050507))) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ACCOUNTS", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("${accounts.size} saved", color = Color(0xFFA4A7B0), fontSize = 11.sp)
                }
                AButton("+ ADD ACCOUNT", solid = true, onClick = onAdd)
            }
            if (accounts.isEmpty()) {
                Text("No account yet. Tap + ADD ACCOUNT.", color = Color(0xFFA4A7B0), fontSize = 13.sp)
            }
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(accounts) { account ->
                    val active = account.uniqueUUID == current?.uniqueUUID
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1D1F27))
                            .border(
                                BorderStroke(if (active) 2.dp else 1.dp, if (active) BlackholeAccent.color else Color(0xFF353842)),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { AccountsManager.setCurrentAccount(account) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        PlayerFace(account = account, avatarSize = 34.dp)
                        Column(Modifier.weight(1f)) {
                            Text(
                                account.username + if (active) "  \u2713" else "",
                                color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1
                            )
                            Text(getAccountTypeName(account), color = Color(0xFFA4A7B0), fontSize = 10.sp)
                        }
                        if (account.isSkinChangeAllowed()) AButton("SKIN") { onSkin(account) }
                        if (!account.isLocalAccount()) AButton("REFRESH") { onRefresh(account) }
                        AButton("UUID") { onCopyUuid(account) }
                        AButton("DELETE") { onDelete(account) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AButton(text: String, solid: Boolean = false, onClick: () -> Unit) {
    Text(
        text, color = if (solid) Color(0xFF101014) else Color.White,
        fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (solid) BlackholeAccent.color else Color(0x14FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    )
}
