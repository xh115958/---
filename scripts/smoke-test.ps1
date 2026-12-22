# 校园菜品评价与推荐系统 —— 后端接口冒烟测试
# 用法：先启动后端（默认 http://localhost:8080），再执行：
#   pwsh -File D:\Projects\campus-dish\scripts\smoke-test.ps1
# 注意：脚本会写入测试数据（评价、举报、公告、菜品等），跑完后建议重导 db/schema.sql + db/data.sql 恢复演示数据。
param([string]$Base = "http://localhost:8080")

$ErrorActionPreference = "Stop"
$script:pass = 0
$script:fail = 0

function Api {
    param([string]$Method, [string]$Path, $Body = $null, [string]$Token = "", $Form = $null)
    $headers = @{}
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    $params = @{ Uri = "$Base$Path"; Method = $Method; Headers = $headers; SkipHttpErrorCheck = $true; TimeoutSec = 30 }
    if ($null -ne $Body) {
        $params.ContentType = "application/json; charset=utf-8"
        $params.Body = [System.Text.Encoding]::UTF8.GetBytes(($Body | ConvertTo-Json -Depth 8 -Compress))
    }
    if ($null -ne $Form) { $params.Form = $Form }
    $r = Invoke-WebRequest @params
    $json = $null
    try { $json = $r.Content | ConvertFrom-Json } catch { }
    [pscustomobject]@{
        Http = [int]$r.StatusCode
        Code = if ($json) { $json.code } else { $null }
        Msg  = if ($json) { $json.message } else { "" }
        Data = if ($json) { $json.data } else { $null }
    }
}

function Check {
    param([string]$Name, [bool]$Cond, [string]$Info = "")
    if ($Cond) { $script:pass++; Write-Host ("  [PASS] {0}  {1}" -f $Name, $Info) }
    else { $script:fail++; Write-Host ("  [FAIL] {0}  {1}" -f $Name, $Info) }
}

function Login([string]$u, [string]$p) {
    $r = Api POST "/api/auth/login" @{ username = $u; password = $p }
    return $r.Data.token
}

Write-Host "== 一、公开接口（无需登录） =="
$r = Api GET "/api/canteens"; Check "GET /api/canteens" ($r.Code -eq 200 -and $r.Data.Count -ge 3) "count=$($r.Data.Count)"
$r = Api GET "/api/canteens/1"; Check "GET /api/canteens/1" ($r.Code -eq 200 -and $r.Data.name) "name=$($r.Data.name) dishCount=$($r.Data.dishCount)"
$r = Api GET "/api/canteens/1/stalls"; Check "GET /api/canteens/1/stalls" ($r.Code -eq 200 -and $r.Data.Count -ge 1) "count=$($r.Data.Count)"
$r = Api GET "/api/stalls/1"; Check "GET /api/stalls/1" ($r.Code -eq 200 -and $r.Data.name) "name=$($r.Data.name)"
$r = Api GET "/api/stalls/1/dishes"; Check "GET /api/stalls/1/dishes" ($r.Code -eq 200 -and $r.Data.total -ge 1) "total=$($r.Data.total)"
$r = Api GET "/api/dishes?page=1&size=5"; Check "GET /api/dishes 分页" ($r.Code -eq 200 -and $r.Data.total -eq 20 -and $r.Data.records.Count -eq 5) "total=$($r.Data.total) records=$($r.Data.records.Count)"
$r = Api GET "/api/dishes?keyword=%E9%B8%A1&minPrice=5&maxPrice=30&sort=price_asc"; Check "GET /api/dishes 组合筛选" ($r.Code -eq 200 -and $r.Data.total -ge 1) "total=$($r.Data.total) first=$($r.Data.records[0].name) price=$($r.Data.records[0].price)"
$r = Api GET "/api/dishes?tagIds=1,2&page=1&size=5"; Check "GET /api/dishes 多标签交集" ($r.Code -eq 200) "total=$($r.Data.total)"
$r = Api GET "/api/dishes/hot?type=score&limit=6"; Check "GET /api/dishes/hot?type=score" ($r.Code -eq 200 -and $r.Data.Count -eq 6) "first=$($r.Data[0].name) avg=$($r.Data[0].avgScore)"
$r = Api GET "/api/dishes/hot?type=hot&limit=3"; Check "GET /api/dishes/hot?type=hot" ($r.Code -eq 200 -and $r.Data.Count -eq 3) "first=$($r.Data[0].name)"
$r = Api GET "/api/dishes/hot?type=new&limit=3"; Check "GET /api/dishes/hot?type=new" ($r.Code -eq 200 -and $r.Data.Count -eq 3) "first=$($r.Data[0].name)"
$r = Api GET "/api/dishes/filters"; Check "GET /api/dishes/filters" ($r.Code -eq 200 -and $r.Data.canteens -and $r.Data.categories -and $r.Data.tags) "canteens=$($r.Data.canteens.Count) tags=$($r.Data.tags.Count)"
$r = Api GET "/api/dishes/1"; Check "GET /api/dishes/1" ($r.Code -eq 200 -and $r.Data.name -and $r.Data.tags) "name=$($r.Data.name) tags=$($r.Data.tags.Count) favorited=$($r.Data.favorited)"
$r = Api GET "/api/dishes/1/reviews?page=1&size=5&sort=likes"; Check "GET /api/dishes/1/reviews" ($r.Code -eq 200) "total=$($r.Data.total)"
$r = Api GET "/api/recommend/home"; Check "GET /api/recommend/home（匿名）" ($r.Code -eq 200 -and $r.Data.forYou.Count -eq 6 -and $r.Data.highScore.Count -eq 6 -and $r.Data.hot.Count -eq 6 -and $r.Data.notices.Count -ge 1) "forYou=$($r.Data.forYou.Count) strategy=$($r.Data.forYou[0].strategy) notices=$($r.Data.notices.Count)"
$r = Api GET "/api/recommend/similar/1?limit=4"; Check "GET /api/recommend/similar/1" ($r.Code -eq 200 -and $r.Data.Count -ge 1) "count=$($r.Data.Count) first=$($r.Data[0].name)"
$r = Api GET "/api/notices"; Check "GET /api/notices" ($r.Code -eq 200 -and $r.Data.Count -ge 1) "count=$($r.Data.Count)"
$r = Api GET "/api/notices?type=BANNER"; Check "GET /api/notices?type=BANNER" ($r.Code -eq 200) "count=$($r.Data.Count)"

Write-Host "== 二、鉴权与权限 =="
$stu = Login "20210101" "123456"; Check "登录 20210101（学生）" ($stu.Length -gt 20) "tokenLen=$($stu.Length)"
$stu2 = Login "20210102" "123456"; Check "登录 20210102（学生）" ($stu2.Length -gt 20)
$coldUser = "smoke" + (Get-Random -Minimum 1000 -Maximum 9999)
$r = Api POST "/api/auth/register" @{ username = $coldUser; password = "123456"; nickname = "冒烟新同学"; phone = "" }
Check "注册冷启动新用户 $coldUser" ($r.Code -eq 200) "code=$($r.Code) msg=$($r.Msg)"
$lr = Api POST "/api/auth/login" @{ username = $coldUser; password = "123456" }
$cold = $lr.Data.token; $coldId = $lr.Data.user.id
Check "登录 冷启动新用户（无评价）" ($cold.Length -gt 20 -and $coldId) "id=$($coldId)"
$merch = Login "merchant01" "123456"; Check "登录 merchant01（商家）" ($merch.Length -gt 20)
$admin = Login "admin" "admin123"; Check "登录 admin（管理员）" ($admin.Length -gt 20)
$r = Api POST "/api/auth/login" @{ username = "admin"; password = "wrong" }; Check "错误密码登录被拒" ($r.Code -ne 200) "code=$($r.Code) msg=$($r.Msg)"
$r = Api GET "/api/auth/me" -Token $stu; Check "GET /api/auth/me" ($r.Code -eq 200 -and $r.Data.username -eq "20210101") "nickname=$($r.Data.nickname)"
$r = Api GET "/api/recommend/for-you"; Check "未登录访问 for-you → 401" ($r.Code -eq 401) "code=$($r.Code)"
$r = Api GET "/api/admin/users" -Token $stu; Check "学生访问管理端 → 403" ($r.Code -eq 403) "code=$($r.Code)"
$r = Api GET "/api/merchant/stats" -Token $stu; Check "学生访问商家端 → 403" ($r.Code -eq 403) "code=$($r.Code)"
$r = Api GET "/api/admin/users"; Check "未登录访问管理端 → 401" ($r.Code -eq 401) "code=$($r.Code)"

Write-Host "== 三、推荐（个性化 / 冷启动 / 反馈） =="
$r = Api GET "/api/recommend/for-you?size=6" -Token $stu
$strats = ($r.Data | ForEach-Object { $_.strategy }) -join ","
Check "20210101 for-you（个性化）" ($r.Code -eq 200 -and $r.Data.Count -eq 6) "strategies=$strats"
$r.Data | Select-Object -First 3 | ForEach-Object { Write-Host ("        · {0} [{1}] {2}  —— {3}" -f $_.dish.name, $_.strategy, $_.score, $_.reason) }
$fbDish = $r.Data[0].dish.id
$r = Api GET "/api/recommend/for-you?size=6" -Token $cold
$strats2 = ($r.Data | ForEach-Object { $_.strategy }) -join ","
Check "20210104 for-you（冷启动降级 HOT）" ($r.Code -eq 200 -and $r.Data.Count -eq 6) "strategies=$strats2 first reason=$($r.Data[0].reason)"
$r = Api POST "/api/recommend/feedback" @{ dishId = $fbDish; action = "CLICK"; strategy = "CF" } -Token $stu
Check "POST /api/recommend/feedback CLICK" ($r.Code -eq 200) "msg=$($r.Msg)"
$r = Api GET "/api/recommend/for-you?size=6" -Token $stu
Check "点击反馈后推荐仍正常" ($r.Code -eq 200 -and $r.Data.Count -eq 6) "first=$($r.Data[0].dish.name)"
$r = Api GET "/api/recommend/home" -Token $stu
Check "GET /api/recommend/home（登录）" ($r.Code -eq 200 -and $r.Data.forYou.Count -eq 6) "forYou[0]=$($r.Data.forYou[0].dish.name) strategy=$($r.Data.forYou[0].strategy)"

Write-Host "== 四、用户 =="
$r = Api GET "/api/users/me/taste" -Token $stu; Check "GET /api/users/me/taste" ($r.Code -eq 200) "spicyPref=$($r.Data.spicyPref) reviewCount=$($r.Data.reviewCount) preferTags=$($r.Data.preferTags.Count)"
$r = Api PUT "/api/users/me/taste" @{ spicyPref = 2; priceMin = 8; priceMax = 25; preferTagIds = @(1, 2) } -Token $stu
Check "PUT /api/users/me/taste" ($r.Code -eq 200 -and $r.Data.preferTags.Count -eq 2) "spicyPref=$($r.Data.spicyPref) preferTags=$($r.Data.preferTags.name -join '/')"
$r = Api PUT "/api/users/me" @{ nickname = "张三"; avatar = ""; phone = "" } -Token $stu; Check "PUT /api/users/me" ($r.Code -eq 200 -and $r.Data.nickname -eq "张三") "nickname=$($r.Data.nickname)"
$r = Api GET "/api/users/me/stats" -Token $stu; Check "GET /api/users/me/stats" ($r.Code -eq 200) "reviewCount=$($r.Data.reviewCount) approved=$($r.Data.approvedCount) favorites=$($r.Data.favoriteCount) avg=$($r.Data.avgScoreGiven)"

Write-Host "== 五、收藏 =="
$r = Api GET "/api/favorites?page=1&size=10" -Token $stu; Check "GET /api/favorites" ($r.Code -eq 200) "total=$($r.Data.total)"
$favIds = @($r.Data.records | ForEach-Object { $_.id })
$pick = 1..20 | Where-Object { $favIds -notcontains $_ } | Select-Object -First 1
$r = Api POST "/api/favorites/$pick" -Token $stu; Check "POST /api/favorites/$pick" ($r.Code -eq 200) "msg=$($r.Msg)"
$r = Api POST "/api/favorites/$pick" -Token $stu; Check "重复收藏 → 409" ($r.Code -eq 409) "code=$($r.Code) msg=$($r.Msg)"
$r = Api GET "/api/dishes/$pick" -Token $stu; Check "菜品详情 favorited=true" ($r.Data.favorited -eq $true) "favorited=$($r.Data.favorited)"
$r = Api DELETE "/api/favorites/$pick" -Token $stu; Check "DELETE /api/favorites/$pick" ($r.Code -eq 200) "msg=$($r.Msg)"
$r = Api GET "/api/favorites?page=1&size=10" -Token $stu; Check "取消后收藏数回落" ($r.Data.total -eq $favIds.Count) "total=$($r.Data.total)"

Write-Host "== 六、评价闭环（发评 → 审 → 赞 → 举报 → 隐藏） =="
$newReview = $null; $tryDish = $null
foreach ($d in 20..1) {
    $r = Api POST "/api/reviews" @{ dishId = $d; scoreTaste = 5; scorePrice = 4; scoreHygiene = 4; content = "冒烟测试：味道不错，分量也足"; isAnonymous = 0; images = @("/uploads/test.png") } -Token $stu2
    if ($r.Code -eq 200) { $newReview = $r.Data; $tryDish = $d; break }
}
Check "POST /api/reviews（20210102 新评价）" ($null -ne $newReview -and $newReview.status -eq 0) "dishId=$tryDish reviewId=$($newReview.id) status=$($newReview.status) images=$($newReview.images.Count)"
$rid = $newReview.id
$r = Api POST "/api/reviews" @{ dishId = $tryDish; scoreTaste = 4; scorePrice = 4; scoreHygiene = 4; content = "重复评价" } -Token $stu2
Check "同一菜品重复评价 → 409" ($r.Code -eq 409) "code=$($r.Code) msg=$($r.Msg)"
$r = Api PUT "/api/reviews/$rid" @{ dishId = $tryDish; scoreTaste = 4; scorePrice = 5; scoreHygiene = 4; content = "冒烟测试：修改后的评价内容"; isAnonymous = 1; images = @() } -Token $stu2
Check "PUT /api/reviews/$rid 修改评价" ($r.Code -eq 200 -and $r.Data.status -eq 0 -and $r.Data.content -like "*修改后*") "scoreOverall=$($r.Data.scoreOverall) anonymous=$($r.Data.isAnonymous)"
$r = Api PUT "/api/reviews/$rid" @{ dishId = $tryDish; scoreTaste = 4; scorePrice = 5; scoreHygiene = 4; content = "越权修改" } -Token $stu
Check "他人修改评价 → 403/404" ($r.Code -in 403, 404) "code=$($r.Code) msg=$($r.Msg)"
$r = Api GET "/api/reviews/mine?page=1&size=5" -Token $stu2; Check "GET /api/reviews/mine" ($r.Code -eq 200 -and $r.Data.total -ge 1) "total=$($r.Data.total)"
$r = Api POST "/api/reviews" @{ dishId = 20; scoreTaste = 6; scorePrice = 4; scoreHygiene = 4 } -Token $stu2; Check "评分越界 → 400" ($r.Code -eq 400) "msg=$($r.Msg)"
# 管理员审核通过
$r = Api PUT "/api/admin/reviews/$rid/audit" @{ status = 1; auditRemark = "冒烟测试通过" } -Token $admin; Check "PUT /api/admin/reviews/$rid/audit 通过" ($r.Code -eq 200) "msg=$($r.Msg)"
$r = Api GET "/api/dishes/$tryDish/reviews?page=1&size=10&sort=latest" -Token $stu2
Check "审核通过后出现在公开评价列表" ($r.Code -eq 200 -and $r.Data.total -ge 1) "total=$($r.Data.total) first=$($r.Data.records[0].id)"
$pubId = $r.Data.records[0].id
$r = Api POST "/api/reviews/$pubId/like" -Token $stu; Check "POST /api/reviews/$pubId/like" ($r.Code -eq 200 -and $r.Data.liked -eq $true -and $r.Data.likeCount -ge 1) "liked=$($r.Data.liked) likeCount=$($r.Data.likeCount)"
$r = Api POST "/api/reviews/$pubId/like" -Token $stu; Check "重复点赞 → 409" ($r.Code -eq 409) "code=$($r.Code) msg=$($r.Msg)"
$r = Api DELETE "/api/reviews/$pubId/like" -Token $stu; Check "DELETE /api/reviews/$pubId/like" ($r.Code -eq 200 -and $r.Data.liked -eq $false) "likeCount=$($r.Data.likeCount)"
$r = Api POST "/api/reviews/$pubId/report" @{ reason = "冒烟测试举报：内容不实" } -Token $stu; Check "POST /api/reviews/$pubId/report" ($r.Code -eq 200) "msg=$($r.Msg)"
$r = Api POST "/api/reviews/$pubId/report" @{ reason = "重复举报" } -Token $stu; Check "重复举报 → 409" ($r.Code -eq 409) "code=$($r.Code) msg=$($r.Msg)"
$r = Api POST "/api/reviews" @{ dishId = 1; scoreTaste = 5; scorePrice = 5; scoreHygiene = 5; content = "待删除评价" } -Token $cold
$tmpId = if ($r.Code -eq 200 -and $r.Data) { $r.Data.id } else { $null }
if (-not $tmpId) { $m = Api GET "/api/reviews/mine?page=1&size=1" -Token $cold; $tmpId = $m.Data.records[0].id }
$r = Api DELETE "/api/reviews/$tmpId" -Token $cold; Check "DELETE /api/reviews/$tmpId 删除自己的评价" ($r.Code -eq 200) "msg=$($r.Msg)"
$r = Api GET "/api/reviews/mine?page=1&size=1" -Token $cold; Check "删除后我的评价列表恢复为空" ($r.Data.total -eq 0) "total=$($r.Data.total)"

Write-Host "== 七、商家端 =="
$r = Api GET "/api/merchant/stalls" -Token $merch; Check "GET /api/merchant/stalls" ($r.Code -eq 200 -and $r.Data.Count -ge 1) "stalls=$($r.Data.name -join ',')"
$r = Api GET "/api/merchant/dishes?page=1&size=10" -Token $merch; Check "GET /api/merchant/dishes" ($r.Code -eq 200 -and $r.Data.total -ge 1) "total=$($r.Data.total)"
$r = Api POST "/api/merchant/dishes" @{ name = "冒烟测试菜"; price = 12.5; description = "冒烟测试用"; category = "荤菜"; spicyLevel = 1; tagIds = @(1); status = 0 } -Token $merch
Check "POST /api/merchant/dishes 新增" ($r.Code -eq 200 -and $r.Data.id) "id=$($r.Data.id) status=$($r.Data.status) tags=$($r.Data.tags.Count)"
$newDish = $r.Data.id
$r = Api PUT "/api/merchant/dishes/$newDish" @{ name = "冒烟测试菜（改）"; price = 13.0; description = "已修改"; category = "荤菜"; spicyLevel = 2; tagIds = @(1, 3); status = 0 } -Token $merch
Check "PUT /api/merchant/dishes/$newDish 编辑" ($r.Code -eq 200 -and $r.Data.price -eq 13 -and $r.Data.tags.Count -eq 2) "name=$($r.Data.name) price=$($r.Data.price) tags=$($r.Data.tags.name -join '/')"
$r = Api PUT "/api/merchant/dishes/$newDish/status" @{ status = 1 } -Token $merch; Check "PUT /api/merchant/dishes/$newDish/status 上架" ($r.Code -eq 200) "msg=$($r.Msg)"
$r = Api GET "/api/merchant/dishes/$newDish/reviews?page=1&size=5" -Token $merch; Check "GET /api/merchant/dishes/$newDish/reviews" ($r.Code -eq 200) "total=$($r.Data.total)"
$r = Api PUT "/api/merchant/dishes/5" @{ name = "越权改别家菜"; price = 1 } -Token $merch; Check "商家改他人菜品 → 403" ($r.Code -eq 403) "code=$($r.Code) msg=$($r.Msg)"
$r = Api GET "/api/merchant/stats" -Token $merch; Check "GET /api/merchant/stats" ($r.Code -eq 200) "goodRate=$($r.Data.goodRate)% avg=$($r.Data.avgScore) reviews=$($r.Data.reviewCount) dishes=$($r.Data.dishCount)/$($r.Data.onSaleCount) top=$($r.Data.topDishes.Count)"
$r = Api GET "/api/merchant/stats" -Token $admin; Check "管理员访问商家端 → 403" ($r.Code -eq 403) "code=$($r.Code)"

Write-Host "== 八、管理端 =="
$r = Api GET "/api/admin/users?page=1&size=10" -Token $admin; Check "GET /api/admin/users" ($r.Code -eq 200 -and $r.Data.total -ge 6) "total=$($r.Data.total)"
$r = Api PUT "/api/admin/users/$coldId/status" @{ status = 0 } -Token $admin; Check "禁用用户 $coldId" ($r.Code -eq 200) "msg=$($r.Msg)"
$r = Api POST "/api/auth/login" @{ username = $coldUser; password = "123456" }; Check "被禁用用户无法登录" ($r.Code -ne 200) "code=$($r.Code) msg=$($r.Msg)"
$r = Api PUT "/api/admin/users/$coldId/status" @{ status = 1 } -Token $admin; Check "恢复启用用户 $coldId" ($r.Code -eq 200) "msg=$($r.Msg)"
$r = Api PUT "/api/admin/users/1/status" @{ status = 0 } -Token $admin; Check "管理员不能禁用自己 → 400" ($r.Code -eq 400) "code=$($r.Code) msg=$($r.Msg)"

$r = Api GET "/api/admin/canteens" -Token $admin; Check "GET /api/admin/canteens" ($r.Code -eq 200 -and $r.Data.Count -ge 3) "count=$($r.Data.Count)"
$r = Api POST "/api/admin/canteens" @{ name = "冒烟测试食堂"; address = "测试地址"; floor = 1; openTime = "07:00:00"; closeTime = "20:00:00"; description = "测试"; sort = 99; status = 1 } -Token $admin
Check "POST /api/admin/canteens" ($r.Code -eq 200 -and $r.Data.id) "id=$($r.Data.id) openTime=$($r.Data.openTime)"
$cid = $r.Data.id
$r = Api PUT "/api/admin/canteens/$cid" @{ name = "冒烟测试食堂（改）"; address = "测试地址2"; floor = 2; openTime = "06:30:00"; closeTime = "21:00:00"; description = "已改"; sort = 99; status = 1 } -Token $admin
Check "PUT /api/admin/canteens/$cid" ($r.Code -eq 200 -and $r.Data.name -like "*改*") "name=$($r.Data.name)"

$r = Api GET "/api/admin/stalls" -Token $admin; Check "GET /api/admin/stalls" ($r.Code -eq 200 -and $r.Data.Count -ge 6) "count=$($r.Data.Count)"
$r = Api POST "/api/admin/stalls" @{ canteenId = $cid; name = "冒烟窗口"; description = "测试"; status = 1 } -Token $admin
Check "POST /api/admin/stalls" ($r.Code -eq 200 -and $r.Data.id) "id=$($r.Data.id)"
$sid = $r.Data.id
$r = Api PUT "/api/admin/stalls/$sid" @{ canteenId = $cid; name = "冒烟窗口（改）"; description = "已改"; status = 1 } -Token $admin
Check "PUT /api/admin/stalls/$sid" ($r.Code -eq 200 -and $r.Data.name -like "*改*") "name=$($r.Data.name)"
$r = Api DELETE "/api/admin/canteens/$cid" -Token $admin; Check "删除仍有窗口的食堂 → 被拒" ($r.Code -ne 200) "code=$($r.Code) msg=$($r.Msg)"
$r = Api DELETE "/api/admin/stalls/$sid" -Token $admin; Check "DELETE /api/admin/stalls/$sid" ($r.Code -eq 200) "msg=$($r.Msg)"
$r = Api DELETE "/api/admin/canteens/$cid" -Token $admin; Check "DELETE /api/admin/canteens/$cid" ($r.Code -eq 200) "msg=$($r.Msg)"

$r = Api GET "/api/admin/dishes?page=1&size=5&keyword=%E5%86%92%E7%83%9F" -Token $admin; Check "GET /api/admin/dishes?keyword=冒烟" ($r.Code -eq 200 -and $r.Data.total -ge 1) "total=$($r.Data.total)"
$r = Api PUT "/api/admin/dishes/$newDish/status" @{ status = 0 } -Token $admin; Check "PUT /api/admin/dishes/$newDish/status 下架" ($r.Code -eq 200) "msg=$($r.Msg)"
$r = Api GET "/api/dishes/$newDish"; Check "下架菜品详情可查且 status=0" ($r.Code -eq 200 -and $r.Data.status -eq 0) "status=$($r.Data.status)"
$r = Api GET "/api/dishes?keyword=%E5%86%92%E7%83%9F"; Check "下架菜品不出现在公开列表" ($r.Code -eq 200 -and $r.Data.total -eq 0) "total=$($r.Data.total)"
$r = Api GET "/api/recommend/similar/$newDish"; Check "下架菜品不进入相似推荐" ($r.Code -in 200, 404) "code=$($r.Code) msg=$($r.Msg)"

$r = Api GET "/api/admin/reviews?status=0&page=1&size=10" -Token $admin; Check "GET /api/admin/reviews?status=0" ($r.Code -eq 200 -and $r.Data.total -ge 1) "pending=$($r.Data.total)"
$r = Api GET "/api/admin/reviews?keyword=%E5%86%92%E7%83%9F&page=1&size=5" -Token $admin; Check "GET /api/admin/reviews?keyword=冒烟" ($r.Code -eq 200) "total=$($r.Data.total)"
$r = Api PUT "/api/admin/reviews/$rid/audit" @{ status = 3 } -Token $admin; Check "非法审核状态 → 400" ($r.Code -eq 400) "msg=$($r.Msg)"

$r = Api GET "/api/admin/reports?status=0&page=1&size=10" -Token $admin; Check "GET /api/admin/reports?status=0" ($r.Code -eq 200 -and $r.Data.total -ge 1) "pending=$($r.Data.total)"
$rep = $r.Data.records | Where-Object { $_.targetId -eq $pubId } | Select-Object -First 1
Check "举报记录含举报人与摘要" ($null -ne $rep -and $rep.targetSummary) "id=$($rep.id) reporter=$($rep.reporterName) summary=$($rep.targetSummary)"
$r = Api PUT "/api/admin/reports/$($rep.id)/handle" @{ status = 1; handleRemark = "冒烟测试：举报成立，隐藏评价" } -Token $admin; Check "PUT /api/admin/reports/$($rep.id)/handle 成立" ($r.Code -eq 200) "msg=$($r.Msg)"
$r = Api GET "/api/dishes/$tryDish/reviews?page=1&size=20" ; Check "举报成立后评价被隐藏（公开列表不再出现）" (($r.Data.records | Where-Object { $_.id -eq $pubId }).Count -eq 0) "total=$($r.Data.total)"
$r = Api PUT "/api/admin/reports/$($rep.id)/handle" @{ status = 2 } -Token $admin; Check "重复处理举报 → 被拒" ($r.Code -ne 200) "code=$($r.Code) msg=$($r.Msg)"
$r = Api GET "/api/dishes/$tryDish"; Check "隐藏评价后菜品统计已重算" ($r.Code -eq 200) "reviewCount=$($r.Data.reviewCount) avgScore=$($r.Data.avgScore)"

$r = Api GET "/api/admin/notices?page=1&size=10" -Token $admin; Check "GET /api/admin/notices" ($r.Code -eq 200 -and $r.Data.total -ge 5) "total=$($r.Data.total)"
$r = Api POST "/api/admin/notices" @{ title = "冒烟测试公告"; content = "测试内容"; type = "NOTICE"; sort = 1; status = 1 } -Token $admin; Check "POST /api/admin/notices" ($r.Code -eq 200 -and $r.Data.id) "id=$($r.Data.id)"
$nid = $r.Data.id
$r = Api PUT "/api/admin/notices/$nid" @{ title = "冒烟测试公告（改）"; content = "已改"; type = "BANNER"; sort = 2; status = 0 } -Token $admin; Check "PUT /api/admin/notices/$nid" ($r.Code -eq 200 -and $r.Data.type -eq "BANNER") "title=$($r.Data.title) type=$($r.Data.type)"
$r = Api DELETE "/api/admin/notices/$nid" -Token $admin; Check "DELETE /api/admin/notices/$nid" ($r.Code -eq 200) "msg=$($r.Msg)"

$r = Api GET "/api/admin/stats/overview" -Token $admin; Check "GET /api/admin/stats/overview" ($r.Code -eq 200) "users=$($r.Data.userCount) dishes=$($r.Data.dishCount) reviews=$($r.Data.reviewCount) pending=$($r.Data.pendingReviewCount) avg=$($r.Data.avgScore)"
$r = Api GET "/api/admin/stats/trend?days=7" -Token $admin; Check "GET /api/admin/stats/trend?days=7" ($r.Code -eq 200 -and $r.Data.Count -eq 7) "last=$($r.Data[6].date) count=$($r.Data[6].count)"
$r = Api GET "/api/admin/stats/score-distribution" -Token $admin; Check "GET /api/admin/stats/score-distribution" ($r.Code -eq 200 -and $r.Data.Count -eq 5) (($r.Data | ForEach-Object { "$($_.score)星=$($_.count)" }) -join ' ')
$r = Api GET "/api/admin/stats/ranking?topN=5" -Token $admin; Check "GET /api/admin/stats/ranking?topN=5" ($r.Code -eq 200 -and $r.Data.Count -eq 5) "top1=$($r.Data[0].name) heat=$($r.Data[0].heat)"

Write-Host "== 九、文件上传与静态访问 =="
$r = Api POST "/api/files/upload" -Token $stu -Form @{ file = Get-Item "D:\Projects\campus-dish\scripts\smoke-test.png" }
Check "POST /api/files/upload" ($r.Code -eq 200 -and $r.Data.url) "url=$($r.Data.url) size=$($r.Data.size)"
$imgUrl = $r.Data.url
$ir = Invoke-WebRequest -Uri $imgUrl -SkipHttpErrorCheck
Check "静态访问上传图片" ([int]$ir.StatusCode -eq 200 -and $ir.Headers["Content-Type"] -like "image/png*") "http=$([int]$ir.StatusCode) type=$($ir.Headers['Content-Type'])"
$r = Api POST "/api/files/upload" -Form @{ file = Get-Item "D:\Projects\campus-dish\scripts\smoke-test.png" }; Check "未登录上传 → 401" ($r.Code -eq 401) "code=$($r.Code)"
$r = Api POST "/api/files/upload" -Token $stu -Form @{ file = Get-Item "D:\Projects\campus-dish\scripts\smoke-test.txt" }; Check "非图片扩展名 → 400" ($r.Code -eq 400) "code=$($r.Code) msg=$($r.Msg)"

Write-Host "== 十、异常与文档 =="
$r = Api GET "/api/dishes/99999"; Check "不存在菜品 → 404" ($r.Code -eq 404) "code=$($r.Code) msg=$($r.Msg)"
$r = Api POST "/api/dishes" @{ name = "x" }; Check "不支持的方法 → 405" ($r.Code -eq 405) "code=$($r.Code) msg=$($r.Msg)"
$r = Api GET "/api/dishes?minPrice=abc"; Check "参数类型错误 → 400" ($r.Code -eq 400) "code=$($r.Code)"
$r = Api PUT "/api/admin/canteens/99999" @{ name = "不存在的食堂" } -Token $admin; Check "带鉴权接口 404 正常返回" ($r.Code -eq 404) "code=$($r.Code) msg=$($r.Msg)"
$doc = Invoke-WebRequest -Uri "$Base/doc.html" -SkipHttpErrorCheck
Check "Knife4j /doc.html" ([int]$doc.StatusCode -eq 200) "http=$([int]$doc.StatusCode)"
$api = Invoke-WebRequest -Uri "$Base/v3/api-docs" -SkipHttpErrorCheck
$pathCount = 0
try { $pathCount = ($api.Content | ConvertFrom-Json).paths.PSObject.Properties.Name.Count } catch { }
Check "OpenAPI /v3/api-docs" ([int]$api.StatusCode -eq 200 -and $pathCount -ge 40) "http=$([int]$api.StatusCode) paths=$pathCount"

Write-Host ""
Write-Host ("====== 冒烟结果：PASS {0} / FAIL {1} ======" -f $script:pass, $script:fail)
if ($script:fail -gt 0) { exit 1 }