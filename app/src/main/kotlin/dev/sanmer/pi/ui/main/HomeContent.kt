package dev.sanmer.pi.ui.main

import android.content.pm.UserInfo
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.AnimatedContentTransitionScope.SlideDirection
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.plus
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.fallback
import dev.sanmer.pi.R
import dev.sanmer.pi.core.res.IPackageInfo
import dev.sanmer.pi.core.res.SplitConfig
import dev.sanmer.pi.ktx.formatFileSize
import dev.sanmer.pi.model.LoadData
import dev.sanmer.pi.ui.component.FilterItem
import dev.sanmer.pi.ui.component.LabelText
import dev.sanmer.pi.ui.ktx.surface
import dev.sanmer.pi.ui.main.HomeViewModel.Content

@Composable
fun HomeContent(
    viewModel: HomeViewModel,
    contentPadding: PaddingValues
) = SharedTransitionLayout {
    AnimatedContent(
        modifier = Modifier.fillMaxSize(),
        targetState = viewModel.currentBackStack,
        transitionSpec = {
            when {
                viewModel.isBack -> slideIntoContainer(
                    towards = SlideDirection.Down,
                    animationSpec = tween(450)
                ) togetherWith slideOutOfContainer(
                    towards = SlideDirection.Up,
                    animationSpec = tween(450)
                )

                else -> slideIntoContainer(
                    towards = SlideDirection.Up,
                    animationSpec = tween(450)
                ) togetherWith slideOutOfContainer(
                    towards = SlideDirection.Down,
                    animationSpec = tween(450)
                )
            }
        },
        contentAlignment = Alignment.Center
    ) { content ->
        val context = LocalContext.current
        when (content) {
            Content.Home -> when (viewModel.state) {
                LoadData.Loading -> Loading(
                    contentPadding = contentPadding
                )

                is LoadData.Success<*> if (viewModel.uris.isEmpty()) -> Placeholder(
                    painter = painterResource(R.drawable.seal_check_fill),
                    contentPadding = contentPadding,
                    tint = MaterialTheme.colorScheme.primary
                )

                is LoadData.Failure -> Placeholder(
                    painter = painterResource(R.drawable.seal_warning_fill),
                    contentPadding = contentPadding,
                    tint = MaterialTheme.colorScheme.error,
                    onClick = viewModel::launchSu
                )

                else -> PackageInfoList(
                    users = viewModel.users,
                    isUserSelected = viewModel::isUserSelected,
                    onPickUser = viewModel::pickUser,
                    uris = viewModel.uris,
                    packageInfo = viewModel::packageInfo,
                    fileNames = viewModel::fileNames,
                    onApk = { uri, apk -> viewModel.install(context, uri, apk) },
                    onApks = { uri, apks -> viewModel.install(context, uri, apks) },
                    onZip = { uri, apk, name -> viewModel.install(context, uri, apk, name) },
                    onViewApks = { uri, apks ->
                        viewModel.backStack.add(Content.Apks(uri, apks))
                    },
                    onViewZip = { uri, zip ->
                        viewModel.backStack.add(Content.Zip(uri, zip.packageInfos))
                    },
                    contentPadding = contentPadding,
                    animatedContentScope = this@AnimatedContent
                )
            }

            is Content.Apks -> {
                BackHandler { viewModel.backStack.removeLastOrNull() }
                ApksContent(
                    base = content.packageInfo.base,
                    onApks = { viewModel.install(context, content.uri, content.packageInfo) },
                    splitConfigs = content.packageInfo.splitConfigs,
                    isSplitSelected = { viewModel.isSplitSelected(content.uri, it) },
                    onPickSplit = { viewModel.pickSplit(content.uri, it) },
                    contentPadding = contentPadding,
                    animatedContentScope = this@AnimatedContent
                )
            }

            is Content.Zip -> {
                BackHandler { viewModel.backStack.removeLastOrNull() }
                ZipContent(
                    fileNames = viewModel.fileNames(content.uri),
                    packageInfo = content.packageInfos::getValue,
                    onZip = { apk, name -> viewModel.install(context, content.uri, apk, name) },
                    contentPadding = contentPadding,
                    animatedContentScope = this@AnimatedContent
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Loading(
    contentPadding: PaddingValues
) = Box(
    modifier = Modifier.padding(contentPadding),
    contentAlignment = Alignment.Center
) {
    ContainedLoadingIndicator(
        modifier = Modifier.size(60.dp)
    )
}

@Composable
private fun Placeholder(
    painter: Painter,
    contentPadding: PaddingValues,
    contentDescription: String? = null,
    tint: Color = LocalContentColor.current,
    onClick: (() -> Unit)? = null
) = Box(
    modifier = Modifier.padding(contentPadding),
    contentAlignment = Alignment.Center
) {
    Icon(
        painter = painter,
        contentDescription = contentDescription,
        tint = tint,
        modifier = Modifier
            .size(60.dp)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = false, radius = 60.dp),
                enabled = onClick != null,
                onClick = { onClick!!() }
            )
    )
}

@Composable
private fun SharedTransitionScope.PackageInfoList(
    users: List<UserInfo>,
    isUserSelected: (UserInfo) -> Boolean,
    onPickUser: (UserInfo) -> Unit,
    uris: List<Uri>,
    packageInfo: (Uri) -> LoadData<IPackageInfo>,
    fileNames: (Uri) -> List<String>,
    onApk: (Uri, IPackageInfo.Apk) -> Unit,
    onApks: (Uri, IPackageInfo.Apks) -> Unit,
    onZip: (Uri, IPackageInfo.Apk, String) -> Unit,
    onViewApks: (Uri, IPackageInfo.Apks) -> Unit,
    onViewZip: (Uri, IPackageInfo.Zip) -> Unit,
    contentPadding: PaddingValues,
    animatedContentScope: AnimatedContentScope
) = LazyColumn(
    contentPadding = PaddingValues(15.dp) + contentPadding,
    verticalArrangement = Arrangement.spacedBy(15.dp, Alignment.CenterVertically),
    reverseLayout = true
) {
    if (users.size > 1) item {
        FlowRow(
            modifier = Modifier
                .surface(
                    shape = MaterialTheme.shapes.large,
                    backgroundColor = MaterialTheme.colorScheme.surface,
                    border = CardDefaults.outlinedCardBorder(false)
                )
                .padding(15.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            users.forEach {
                FilterItem(
                    selected = isUserSelected(it),
                    onClick = { onPickUser(it) },
                    label = it.name
                )
            }
        }
    }

    items(
        items = uris,
        key = { it }
    ) { uri ->
        AnimatedContent(
            targetState = packageInfo(uri),
            transitionSpec = {
                scaleIn(
                    animationSpec = tween(450)
                ) togetherWith scaleOut(
                    animationSpec = tween(450)
                )
            },
            contentAlignment = Alignment.Center
        ) { packageInfo ->
            packageInfo.onLoading {
                LinearProgressIndicator(
                    modifier = Modifier
                        .surface(
                            shape = MaterialTheme.shapes.large,
                            backgroundColor = MaterialTheme.colorScheme.surface,
                            border = CardDefaults.outlinedCardBorder(false)
                        )
                        .padding(15.dp)
                        .fillMaxWidth()
                        .height(6.dp)
                )
            }.onSuccess { packageInfo ->
                when (packageInfo) {
                    is IPackageInfo.Apk -> PackageInfoItem(
                        packageInfo = packageInfo,
                        onClick = { onApk(uri, packageInfo) },
                        label = "APK",
                        animatedContentScope = animatedContentScope
                    )

                    is IPackageInfo.Apks -> PackageInfoItem(
                        packageInfo = packageInfo.base,
                        onClick = { onApks(uri, packageInfo) },
                        onLongClick = { onViewApks(uri, packageInfo) },
                        label = "APKS",
                        animatedContentScope = animatedContentScope
                    )

                    is IPackageInfo.Zip -> {
                        val fileNames = fileNames(uri)
                        val first = packageInfo.packageInfos.getValue(fileNames[0])
                        PackageInfoItem(
                            packageInfo = first,
                            onClick = { onZip(uri, first, fileNames[0]) },
                            onLongClick = { onViewZip(uri, packageInfo) },
                            label = "ZIP",
                            animatedContentScope = animatedContentScope
                        )
                    }
                }
            }.onFailure { error ->
                Text(
                    text = remember(uri) {
                        "${error.javaClass.name}(${error.message.orEmpty()})"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier
                        .fillMaxWidth()
                        .surface(
                            shape = MaterialTheme.shapes.large,
                            backgroundColor = MaterialTheme.colorScheme.surface,
                            border = CardDefaults.outlinedCardBorder(false)
                        )
                        .padding(15.dp)
                )
            }
        }
    }
}

@Composable
private fun SharedTransitionScope.PackageInfoItem(
    packageInfo: IPackageInfo.Apk,
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    label: String = "",
    animatedContentScope: AnimatedContentScope
) = Row(
    modifier = Modifier
        .sharedElement(
            sharedContentState = rememberSharedContentState(packageInfo.packageInfo.packageName),
            animatedVisibilityScope = animatedContentScope
        )
        .fillMaxWidth()
        .surface(
            shape = MaterialTheme.shapes.large,
            backgroundColor = MaterialTheme.colorScheme.surface,
            border = CardDefaults.outlinedCardBorder(false)
        )
        .combinedClickable(
            enabled = onClick != null,
            onClick = { onClick!!() },
            onLongClick = onLongClick
        )
        .padding(15.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(15.dp)
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        AsyncImage(
            model = ImageRequest.Builder(LocalContext.current)
                .data(packageInfo.packageInfo.icon)
                .fallback(R.drawable.question_mark)
                .build(),
            contentDescription = null,
            modifier = Modifier
                .sharedElement(
                    sharedContentState = rememberSharedContentState("Image-${packageInfo.packageInfo.packageName}"),
                    animatedVisibilityScope = animatedContentScope
                )
                .size(48.dp)
        )

        if (label.isNotEmpty()) LabelText(
            text = label
        )
    }

    Column {
        Text(
            text = packageInfo.packageInfo.label ?: packageInfo.packageInfo.packageName,
            style = MaterialTheme.typography.titleMedium
        )

        if (packageInfo.packageInfo.label != null) Text(
            text = packageInfo.packageInfo.packageName,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = remember(packageInfo.packageInfo.packageName) {
                packageInfo.versionDiff()
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = remember(packageInfo.packageInfo.packageName) {
                packageInfo.sdkVersionDiff()
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun IPackageInfo.Apk.versionDiff() = buildString {
    append("${currentPackageInfo.versionName} (${currentPackageInfo.versionCode})")
    if (currentPackageInfo.versionCode != packageInfo.versionCode) {
        append(" → ${packageInfo.versionName} (${packageInfo.versionCode})")
    }
}

private fun AnnotatedString.Builder.diff(a: Any, b: Any) {
    append("$a"); if (a != b) append(" → $b")
}

private fun IPackageInfo.Apk.sdkVersionDiff() = buildAnnotatedString {
    val valueStyle = SpanStyle(fontWeight = FontWeight.Normal)
    append("Target: ")
    withStyle(valueStyle) {
        diff(currentPackageInfo.targetSdkVersion, packageInfo.targetSdkVersion)
    }
    append(" Min: ")
    withStyle(valueStyle) {
        diff(currentPackageInfo.minSdkVersion, packageInfo.minSdkVersion)
    }
    append(" Compile: ")
    withStyle(valueStyle) {
        diff(currentPackageInfo.compileSdkVersion, packageInfo.compileSdkVersion)
    }
    append(" Size: ")
    withStyle(valueStyle) {
        append(sizeBytes.formatFileSize())
    }
}

@Composable
private fun SharedTransitionScope.ApksContent(
    base: IPackageInfo.Apk,
    onApks: () -> Unit,
    splitConfigs: List<SplitConfig>,
    isSplitSelected: (SplitConfig) -> Boolean,
    onPickSplit: (SplitConfig) -> Unit,
    contentPadding: PaddingValues,
    animatedContentScope: AnimatedContentScope
) = LazyColumn(
    contentPadding = PaddingValues(15.dp) + contentPadding,
    verticalArrangement = Arrangement.spacedBy(15.dp, Alignment.CenterVertically),
) {
    item {
        PackageInfoItem(
            packageInfo = base,
            onClick = onApks,
            animatedContentScope = animatedContentScope
        )
    }

    items(
        items = splitConfigs,
        key = { it.fileName }
    ) { splitConfig ->
        SplitConfigItem(
            splitConfig = splitConfig,
            isSelected = isSplitSelected(splitConfig),
            onClick = { onPickSplit(splitConfig) }
        )
    }
}

@Composable
private fun SplitConfigItem(
    splitConfig: SplitConfig,
    isSelected: Boolean,
    onClick: () -> Unit
) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .surface(
            shape = MaterialTheme.shapes.large,
            backgroundColor = MaterialTheme.colorScheme.surface,
            border = CardDefaults.outlinedCardBorder(false)
        )
        .clickable(
            enabled = !splitConfig.isDisabled,
            onClick = onClick
        )
        .padding(15.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(15.dp)
) {
    Icon(
        painter = splitConfig.type.icon(),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.tertiary,
        modifier = Modifier.size(30.dp)
    )

    Column(
        modifier = Modifier.weight(1f)
    ) {
        Text(
            text = splitConfig.name,
            style = MaterialTheme.typography.titleMedium
        )

        if (splitConfig.configForSplit.isEmpty()) {
            Text(
                text = remember(splitConfig.fileName) {
                    splitConfig.sizeBytes.formatFileSize()
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                splitConfig.requiredSplitTypes.forEach {
                    Icon(
                        painter = it.icon(),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            Text(
                text = splitConfig.configForSplit,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = remember(splitConfig.fileName) {
                    splitConfig.sizeBytes.formatFileSize()
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    when {
        isSelected -> Icon(
            painter = painterResource(R.drawable.check_circle_fill),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(30.dp)
        )

        splitConfig.isDisabled -> Icon(
            painter = painterResource(R.drawable.x_circle_fill),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
private fun SplitConfig.Type.icon() = painterResource(
    when (this) {
        is SplitConfig.Type.Feature -> R.drawable.subtract
        is SplitConfig.Type.Abi -> R.drawable.cpu
        is SplitConfig.Type.Density -> R.drawable.image
        is SplitConfig.Type.Language -> R.drawable.translate
        is SplitConfig.Type.Unspecified -> R.drawable.question_mark
    }
)

@Composable
private fun SharedTransitionScope.ZipContent(
    fileNames: List<String>,
    packageInfo: (String) -> IPackageInfo.Apk,
    onZip: (IPackageInfo.Apk, String) -> Unit,
    contentPadding: PaddingValues,
    animatedContentScope: AnimatedContentScope
) = LazyColumn(
    contentPadding = PaddingValues(15.dp) + contentPadding,
    verticalArrangement = Arrangement.spacedBy(15.dp, Alignment.CenterVertically),
) {
    items(
        items = fileNames,
        key = { it }
    ) { fileName ->
        val packageInfo = packageInfo(fileName)
        PackageInfoItem(
            packageInfo = packageInfo,
            onClick = { onZip(packageInfo, fileName) },
            animatedContentScope = animatedContentScope
        )
    }
}